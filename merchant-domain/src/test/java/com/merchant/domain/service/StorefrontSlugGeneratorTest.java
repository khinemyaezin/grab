package com.merchant.domain.service;

import com.merchant.domain.valueobject.StorefrontSlug;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StorefrontSlugGeneratorTest {
    private final StorefrontSlugGenerator generator = new StorefrontSlugGenerator();

    @Test
    void normalizeBase_foldsDiacriticsAndCollapsesPunctuation() {
        String slug = generator.normalizeBase("  Café   &  Urban!! Wear  ");
        assertThat(slug).isEqualTo("cafe-urban-wear");
    }

    @Test
    void normalizeBase_fallsBackToStoreForNonAsciiAndSymbols() {
        String myanmarSlug = generator.normalizeBase("မြန်မာဆိုင်");
        String symbolSlug = generator.normalizeBase("!!!@@@");
        String blankSlug = generator.normalizeBase("   ");
        assertThat(myanmarSlug).isEqualTo("store");
        assertThat(symbolSlug).isEqualTo("store");
        assertThat(blankSlug).isEqualTo("store");
    }

    @Test
    void normalizeBase_avoidsReservedPlatformRoutes() {
        assertThat(generator.normalizeBase("Admin")).isEqualTo("admin-store");
        assertThat(generator.normalizeBase("API")).isEqualTo("api-store");
        assertThat(generator.normalizeBase("Marketplace")).isEqualTo("marketplace-store");
        assertThat(generator.normalizeBase("s")).isEqualTo("s-store");
        assertThat(generator.isReserved("checkout")).isTrue();
        assertThat(generator.isReserved("urban-wear")).isFalse();
    }

    @Test
    void normalizeBase_truncatesCleanlyWithoutTrailingHyphen() {
        String longName = "a".repeat(254) + " brand";
        String slug = generator.normalizeBase(longName);
        assertThat(slug.length()).isLessThanOrEqualTo(StorefrontSlug.MAX_LENGTH);
        assertThat(slug).doesNotEndWith("-");
    }

    @Test
    void candidateForAttempt_producesDeterministicThenFallbackSuffixes() {
        StorefrontSlug first = generator.candidateForAttempt("urban-wear", 0, "xyz9");
        StorefrontSlug second = generator.candidateForAttempt("urban-wear", 1, "xyz9");
        StorefrontSlug third = generator.candidateForAttempt("urban-wear", 2, "xyz9");
        StorefrontSlug fallback = generator.candidateForAttempt("urban-wear", 21, "ab12cd");

        assertThat(first.value()).isEqualTo("urban-wear");
        assertThat(second.value()).isEqualTo("urban-wear-2");
        assertThat(third.value()).isEqualTo("urban-wear-3");
        assertThat(fallback.value()).isEqualTo("urban-wear-ab12cd");
    }

    @Test
    void candidateForAttempt_truncatesBaseToFitSuffixWithinMaxLength() {
        String longBase = "x".repeat(StorefrontSlug.MAX_LENGTH);
        StorefrontSlug candidate = generator.candidateForAttempt(longBase, 1, "abcd");

        assertThat(candidate.value().length()).isEqualTo(StorefrontSlug.MAX_LENGTH);
        assertThat(candidate.value()).endsWith("-2");
    }
}
