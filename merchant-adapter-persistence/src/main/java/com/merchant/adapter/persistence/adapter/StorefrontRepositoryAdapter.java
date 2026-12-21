package com.merchant.adapter.persistence.adapter;

import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.Id;
import com.grab.framework.support.PersistenceExecutor;
import com.merchant.adapter.persistence.entity.StorefrontEntity;
import com.merchant.adapter.persistence.exception.MerchantInfraError;
import com.merchant.adapter.persistence.exception.MerchantInfraException;
import com.merchant.adapter.persistence.mapper.jpa.impl.StorefrontJpaAssembler;
import com.merchant.adapter.persistence.repository.jpa.StorefrontJpaRepository;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.valueobject.StorefrontSlug;
import com.merchant.domain.valueobject.StorefrontSlugCooldown;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
public class StorefrontRepositoryAdapter implements StorefrontRepository {
    private static final String DEFAULT_MERCHANT_INDEX = "uq_storefronts_default_merchant";
    private static final String SLUG_UNIQUE_CONSTRAINT = "storefronts_slug_key";
    private static final String SLUG_COOLDOWN_PK_CONSTRAINT = "storefront_slug_cooldowns_pkey";

    private final StorefrontJpaRepository storefronts;
    private final StorefrontJpaAssembler assembler;
    private final DomainEventProducer events;
    private final PersistenceExecutor executor;

    @Override
    public Optional<Storefront> findById(Id id) {
        return executor.query("Storefront", () ->
                storefronts.findByUuid(id.getValue()).map(assembler::toDomain));
    }

    @Override
    public List<Storefront> findByMerchantId(Id merchantId) {
        return executor.query("Storefront", () ->
                storefronts.findByMerchantIdOrderByCreatedAtDesc(merchantId.getValue())
                        .stream()
                        .map(assembler::toDomain)
                        .toList());
    }

    @Override
    public Optional<Storefront> findDefaultByMerchantId(Id merchantId) {
        return executor.query("Storefront", () ->
                storefronts.findByMerchantIdAndDefaultStorefrontTrue(merchantId.getValue())
                        .map(assembler::toDomain));
    }

    @Override
    public boolean existsSlug(StorefrontSlug slug, Id excludingId) {
        return executor.query("Storefront", () -> excludingId == null
                ? storefronts.existsBySlug(slug.value())
                : storefronts.existsBySlugExcludingUuid(slug.value(), excludingId.getValue()));
    }

    @Override
    public boolean existsActiveSlugCooldownForOtherStorefront(
            StorefrontSlug slug,
            Id excludingStorefrontId,
            Instant now
    ) {
        return executor.query("Storefront", () -> excludingStorefrontId == null
                ? storefronts.existsActiveSlugCooldown(slug.value(), now)
                : storefronts.existsActiveSlugCooldownExcludingUuid(
                        slug.value(), excludingStorefrontId.getValue(), now));
    }

    @Override
    public Storefront save(Storefront storefront) {
        try {
            return executor.command("Storefront", () -> {
                String storefrontId = storefront.getId().getValue();
                List<String> cooldownSlugs = storefront.getSlugCooldowns().stream()
                        .map(cooldown -> cooldown.slug().value())
                        .toList();
                if (!cooldownSlugs.isEmpty()) {
                    storefronts.deleteExpiredCooldownsForSlugsExcludingOwner(
                            cooldownSlugs,
                            storefrontId,
                            Instant.now()
                    );
                }
                StorefrontEntity existing = storefronts.findByUuid(storefrontId).orElse(null);
                StorefrontEntity saved = storefronts.saveAndFlush(assembler.toEntity(storefront, existing));
                List<Event> pending = storefront.pullEvents();
                events.produce("Storefront", storefrontId, pending);
                return assembler.toDomain(saved);
            });
        } catch (MerchantInfraException exception) {
            if (exception.getMessageSource() instanceof MerchantInfraError.PersistenceConflict) {
                rethrowIfKnownConstraint(storefront, exception);
            }
            throw exception;
        }
    }

    private void rethrowIfKnownConstraint(Storefront storefront, Throwable failure) {
        String constraintName = constraintName(failure);
        if (DEFAULT_MERCHANT_INDEX.equals(constraintName)) {
            throw new MerchantDomainException(
                    new MerchantDomainError.DuplicateDefaultStorefront(storefront.getMerchantId().getValue()),
                    "Merchant already has a default storefront"
            );
        }
        if (SLUG_UNIQUE_CONSTRAINT.equals(constraintName)) {
            throw new MerchantDomainException(
                    new MerchantDomainError.DuplicateSlug(storefront.getSlug().value()),
                    "Storefront slug is already used"
            );
        }
        if (SLUG_COOLDOWN_PK_CONSTRAINT.equals(constraintName)) {
            List<StorefrontSlugCooldown> cooldowns = storefront.getSlugCooldowns();
            String collidedSlug = cooldowns.isEmpty()
                    ? storefront.getSlug().value()
                    : cooldowns.getLast().slug().value();
            throw new MerchantDomainException(
                    new MerchantDomainError.SlugInCooldown(collidedSlug),
                    "Storefront slug is temporarily reserved"
            );
        }
    }

    private String constraintName(Throwable failure) {
        Throwable cause = failure;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation) {
                return violation.getConstraintName();
            }
            cause = cause.getCause();
        }
        return null;
    }
}
