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
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;

import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
public class StorefrontRepositoryAdapter implements StorefrontRepository {
    private static final String DEFAULT_MERCHANT_INDEX = "uq_storefronts_default_merchant";
    private static final String SLUG_UNIQUE_CONSTRAINT = "storefronts_slug_key";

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
        return executor.query("Storefront", () -> {
            if (excludingId == null) {
                return storefronts.existsBySlug(slug.value());
            }
            return storefronts.existsBySlugExcludingUuid(slug.value(), excludingId.getValue());
        });
    }

    @Override
    public Storefront save(Storefront storefront) {
        try {
            return executor.command("Storefront", () -> {
                StorefrontEntity existing = storefronts.findByUuid(storefront.getId().getValue()).orElse(null);
                StorefrontEntity saved = storefronts.saveAndFlush(assembler.toEntity(storefront, existing));
                List<Event> pending = storefront.pullEvents();
                events.produce("Storefront", storefront.getId().getValue(), pending);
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
            MerchantDomainError.DuplicateDefaultStorefront error =
                    new MerchantDomainError.DuplicateDefaultStorefront(storefront.getMerchantId().getValue());
            throw new MerchantDomainException(error, "Merchant already has a default storefront");
        }
        if (SLUG_UNIQUE_CONSTRAINT.equals(constraintName)) {
            MerchantDomainError.DuplicateSlug error = new MerchantDomainError.DuplicateSlug(storefront.getSlug().value());
            throw new MerchantDomainException(error, "Storefront slug is already used");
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
