package com.merchant.adapter.persistence.repository.jpa;

import com.merchant.adapter.persistence.entity.StorefrontEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StorefrontJpaRepository extends JpaRepository<StorefrontEntity, Long> {
    Optional<StorefrontEntity> findByUuid(String uuid);

    List<StorefrontEntity> findByMerchantIdOrderByCreatedAtDesc(String merchantId);

    Optional<StorefrontEntity> findByMerchantIdAndDefaultStorefrontTrue(String merchantId);

    boolean existsBySlug(String slug);

    @Query("""
            select (count(storefront) > 0) from StorefrontEntity storefront
            where storefront.slug = :slug
              and storefront.uuid <> :excludingUuid
            """)
    boolean existsBySlugExcludingUuid(@Param("slug") String slug, @Param("excludingUuid") String excludingUuid);

    @Query("""
            select (count(cooldown) > 0) from StorefrontSlugCooldownEntity cooldown
            where cooldown.slug = :slug
              and cooldown.expiresAt > :now
            """)
    boolean existsActiveSlugCooldown(@Param("slug") String slug, @Param("now") Instant now);

    @Query("""
            select (count(cooldown) > 0) from StorefrontSlugCooldownEntity cooldown
            where cooldown.slug = :slug
              and cooldown.storefrontUuid <> :excludingUuid
              and cooldown.expiresAt > :now
            """)
    boolean existsActiveSlugCooldownExcludingUuid(
            @Param("slug") String slug,
            @Param("excludingUuid") String excludingUuid,
            @Param("now") Instant now
    );

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query("""
            delete from StorefrontSlugCooldownEntity cooldown
            where cooldown.slug in :slugs
              and cooldown.storefrontUuid <> :ownerUuid
              and cooldown.expiresAt <= :now
            """)
    int deleteExpiredCooldownsForSlugsExcludingOwner(
            @Param("slugs") Collection<String> slugs,
            @Param("ownerUuid") String ownerUuid,
            @Param("now") Instant now
    );
}
