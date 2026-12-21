package com.merchant.domain.aggregate;

import com.grab.framework.domain.AggregateRoot;
import com.grab.framework.id.Id;
import com.merchant.domain.enums.StorefrontStatus;
import com.merchant.domain.event.StorefrontBrandingUpdatedEvent;
import com.merchant.domain.event.StorefrontCreatedEvent;
import com.merchant.domain.event.StorefrontStatusChangedEvent;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.policy.StorefrontSlugPolicy;
import com.merchant.domain.valueobject.LifecycleReason;
import com.merchant.domain.valueobject.StorefrontBranding;
import com.merchant.domain.valueobject.StorefrontMediaAsset;
import com.merchant.domain.valueobject.StorefrontMediaKey;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import com.merchant.domain.valueobject.StorefrontSlugCooldown;
import lombok.Getter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Getter
public class Storefront extends AggregateRoot<Id> {
    private final Id merchantId;
    private StorefrontName name;
    private StorefrontSlug slug;
    private StorefrontBranding branding;
    private StorefrontStatus status;
    private final boolean defaultStorefront;
    private LifecycleReason lifecycleReason;
    private final List<StorefrontSlugCooldown> slugCooldowns;
    private final Instant createdAt;
    private Instant updatedAt;
    private final long version;

    public Storefront(
            Id id,
            Id merchantId,
            StorefrontName name,
            StorefrontSlug slug,
            StorefrontBranding branding,
            StorefrontStatus status,
            boolean defaultStorefront,
            LifecycleReason lifecycleReason,
            List<StorefrontSlugCooldown> slugCooldowns,
            Instant createdAt,
            Instant updatedAt,
            long version
    ) {
        super(id);
        this.merchantId = Objects.requireNonNull(merchantId, "merchantId is required");
        this.name = Objects.requireNonNull(name, "storefront name is required");
        this.slug = Objects.requireNonNull(slug, "storefront slug is required");
        this.branding = branding == null ? StorefrontBranding.empty() : branding;
        this.status = Objects.requireNonNull(status, "storefront status is required");
        this.defaultStorefront = defaultStorefront;
        this.lifecycleReason = lifecycleReason;
        this.slugCooldowns = slugCooldowns == null ? new ArrayList<>() : new ArrayList<>(slugCooldowns);
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt is required");
        this.version = version;
    }

    public static Storefront createDraft(
            Id id,
            Id merchantId,
            StorefrontName name,
            StorefrontSlug slug,
            Instant now
    ) {
        return create(id, merchantId, name, slug, StorefrontStatus.DRAFT, false, now);
    }

    public static Storefront createDefaultActive(
            Id id,
            Id merchantId,
            StorefrontName name,
            StorefrontSlug slug,
            Instant now
    ) {
        return create(id, merchantId, name, slug, StorefrontStatus.ACTIVE, true, now);
    }

    private static Storefront create(
            Id id,
            Id merchantId,
            StorefrontName name,
            StorefrontSlug slug,
            StorefrontStatus initialStatus,
            boolean defaultStorefront,
            Instant now
    ) {
        Storefront storefront = new Storefront(
                id,
                merchantId,
                name,
                slug,
                StorefrontBranding.empty(),
                initialStatus,
                defaultStorefront,
                null,
                List.of(),
                now,
                now,
                0
        );
        storefront.addEvent(new StorefrontCreatedEvent(
                id.getValue(),
                merchantId.getValue(),
                name.value(),
                slug.value(),
                initialStatus.name(),
                1,
                now
        ));
        return storefront;
    }

    public List<StorefrontSlugCooldown> getSlugCooldowns() {
        return List.copyOf(slugCooldowns);
    }

    public void updateBranding(
            StorefrontName newName,
            StorefrontSlug newSlug,
            StorefrontBranding newBranding,
            Instant now
    ) {
        requireEditable();
        Objects.requireNonNull(newName, "storefront name is required");
        Objects.requireNonNull(newSlug, "storefront slug is required");
        Objects.requireNonNull(newBranding, "storefront branding is required");
        Objects.requireNonNull(now, "now is required");

        StorefrontName previousName = this.name;
        StorefrontSlug previousSlug = this.slug;
        StorefrontBranding previousBranding = this.branding;

        if (!previousSlug.equals(newSlug)) {
            slugCooldowns.removeIf(cooldown ->
                    !cooldown.isActiveAt(now) || cooldown.matches(newSlug) || cooldown.matches(previousSlug));
            slugCooldowns.add(StorefrontSlugCooldown.forRenamedSlug(
                    previousSlug,
                    now,
                    StorefrontSlugPolicy.COOLDOWN_DURATION
            ));
        }

        List<StorefrontMediaKey> replacedMediaKeys = collectReplacedMediaKeys(previousBranding, newBranding);

        this.name = newName;
        this.slug = newSlug;
        this.branding = newBranding;
        this.updatedAt = now;

        addEvent(new StorefrontBrandingUpdatedEvent(
                getId(),
                merchantId,
                previousName,
                this.name,
                previousSlug,
                this.slug,
                this.branding,
                replacedMediaKeys,
                version + 1,
                now
        ));
    }

    private List<StorefrontMediaKey> collectReplacedMediaKeys(
            StorefrontBranding previousBranding,
            StorefrontBranding nextBranding
    ) {
        List<StorefrontMediaKey> replaced = new ArrayList<>();
        addIfReplaced(replaced, previousBranding.logo(), nextBranding.logo());
        addIfReplaced(replaced, previousBranding.banner(), nextBranding.banner());
        return List.copyOf(replaced);
    }

    private void addIfReplaced(
            List<StorefrontMediaKey> target,
            StorefrontMediaAsset previousAsset,
            StorefrontMediaAsset nextAsset
    ) {
        if (previousAsset == null) {
            return;
        }
        if (nextAsset != null && previousAsset.storageKey().equals(nextAsset.storageKey())) {
            return;
        }
        target.add(previousAsset.storageKey());
    }

    public void requireEditable() {
        if (!status.isEditable()) {
            throw invalidTransition(StorefrontStatus.CLOSED.name());
        }
    }

    public void activate(Instant now) {
        if (!status.canActivate()) {
            throw invalidTransition(StorefrontStatus.ACTIVE.name());
        }
        transition(StorefrontStatus.ACTIVE, null, now);
    }

    public void suspend(LifecycleReason reason, Instant now) {
        if (!status.canSuspend()) {
            throw invalidTransition(StorefrontStatus.SUSPENDED.name());
        }
        transition(StorefrontStatus.SUSPENDED, Objects.requireNonNull(reason, "lifecycle reason is required"), now);
    }

    public void reactivate(Instant now) {
        if (!status.canReactivate()) {
            throw invalidTransition(StorefrontStatus.ACTIVE.name());
        }
        transition(StorefrontStatus.ACTIVE, null, now);
    }

    public void close(LifecycleReason reason, Instant now) {
        if (!status.canClose()) {
            throw invalidTransition(StorefrontStatus.CLOSED.name());
        }
        transition(StorefrontStatus.CLOSED, Objects.requireNonNull(reason, "lifecycle reason is required"), now);
    }

    private void transition(StorefrontStatus target, LifecycleReason reason, Instant now) {
        Objects.requireNonNull(now, "now is required");
        StorefrontStatus previous = this.status;
        this.status = target;
        this.lifecycleReason = reason;
        this.updatedAt = now;
        addEvent(new StorefrontStatusChangedEvent(
                getId().getValue(),
                merchantId.getValue(),
                slug.value(),
                previous.name(),
                target.name(),
                version + 1,
                now
        ));
    }

    private MerchantDomainException invalidTransition(String requested) {
        return new MerchantDomainException(
                new MerchantDomainError.InvalidStorefrontTransition(status.name(), requested),
                "Storefront cannot perform this transition from " + status
        );
    }
}
