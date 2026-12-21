package com.merchant.domain.service;

import com.merchant.domain.policy.StorefrontSlugPolicy;
import com.merchant.domain.valueobject.StorefrontSlug;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class StorefrontSlugGenerator {
    public static final String FALLBACK_SLUG = "store";
    public static final int MAX_DETERMINISTIC_ATTEMPTS = 20;

    private static final String RESERVED_SUFFIX = "-store";
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");
    private static final Pattern EDGE_HYPHENS = Pattern.compile("^-+|-+$");

    private final StorefrontSlugPolicy slugPolicy;

    public StorefrontSlugGenerator() {
        this.slugPolicy = new StorefrontSlugPolicy();
    }

    public StorefrontSlugGenerator(StorefrontSlugPolicy slugPolicy) {
        this.slugPolicy = slugPolicy;
    }

    public String normalizeBase(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            return FALLBACK_SLUG;
        }
        String normalized = Normalizer.normalize(displayName, Normalizer.Form.NFKD);
        Matcher combiningMatcher = COMBINING_MARKS.matcher(normalized);
        String withoutDiacritics = combiningMatcher.replaceAll("");
        String lowercased = withoutDiacritics.toLowerCase(Locale.ROOT);
        Matcher nonAlnumMatcher = NON_ALNUM.matcher(lowercased);
        String hyphenated = nonAlnumMatcher.replaceAll("-");
        Matcher edgeMatcher = EDGE_HYPHENS.matcher(hyphenated);
        String cleaned = edgeMatcher.replaceAll("");
        if (cleaned.isEmpty()) {
            return FALLBACK_SLUG;
        }
        String truncated = truncate(cleaned, StorefrontSlug.MAX_LENGTH);
        if (slugPolicy.isReserved(truncated)) {
            return truncate(truncated, StorefrontSlug.MAX_LENGTH - RESERVED_SUFFIX.length()) + RESERVED_SUFFIX;
        }
        return truncated;
    }

    public boolean isReserved(String slug) {
        return slugPolicy.isReserved(slug);
    }

    public StorefrontSlug candidateForAttempt(String baseSlug, int attempt, String fallbackSuffix) {
        String safeBase = normalizeBase(baseSlug);
        if (attempt <= 0) {
            return new StorefrontSlug(safeBase);
        }
        String suffix;
        if (attempt <= MAX_DETERMINISTIC_ATTEMPTS) {
            int numericSuffix = attempt + 1;
            suffix = "-" + numericSuffix;
        } else {
            String sanitizedFallback = sanitizeSuffix(fallbackSuffix);
            suffix = "-" + sanitizedFallback;
        }
        int maxBaseLength = StorefrontSlug.MAX_LENGTH - suffix.length();
        String truncatedBase = truncate(safeBase, maxBaseLength);
        String candidate = truncatedBase + suffix;
        return new StorefrontSlug(candidate);
    }

    private String sanitizeSuffix(String fallbackSuffix) {
        if (fallbackSuffix == null || fallbackSuffix.isBlank()) {
            return "alt";
        }
        String lowercased = fallbackSuffix.toLowerCase(Locale.ROOT);
        Matcher nonAlnumMatcher = NON_ALNUM.matcher(lowercased);
        String hyphenated = nonAlnumMatcher.replaceAll("-");
        Matcher edgeMatcher = EDGE_HYPHENS.matcher(hyphenated);
        String cleaned = edgeMatcher.replaceAll("");
        if (cleaned.isEmpty()) {
            return "alt";
        }
        return truncate(cleaned, 16);
    }

    private String truncate(String value, int maxLength) {
        if (value.length() <= maxLength) {
            return value;
        }
        String cut = value.substring(0, maxLength);
        Matcher edgeMatcher = EDGE_HYPHENS.matcher(cut);
        String trimmed = edgeMatcher.replaceAll("");
        if (trimmed.isEmpty()) {
            return FALLBACK_SLUG;
        }
        return trimmed;
    }
}
