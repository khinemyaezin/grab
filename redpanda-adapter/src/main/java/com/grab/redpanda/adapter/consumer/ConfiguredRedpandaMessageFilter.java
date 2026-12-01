package com.grab.redpanda.adapter.consumer;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ConfiguredRedpandaMessageFilter implements RedpandaMessageFilter {

    private static final String WILDCARD = "*";
    private static final String VERSION_SEPARATOR = ":";

    private final boolean acceptAll;
    private final Set<String> acceptedExact;
    private final Set<String> acceptedTypes;
    private final Set<String> ignoredExact;
    private final Set<String> ignoredTypes;

    public ConfiguredRedpandaMessageFilter(
            List<String> subscribedEvents,
            List<String> ignoredEvents
    ) {
        Set<String> parsedAcceptedExact = new HashSet<>();
        Set<String> parsedAcceptedTypes = new HashSet<>();
        boolean wildcard = parseRules(subscribedEvents, parsedAcceptedExact, parsedAcceptedTypes);

        Set<String> parsedIgnoredExact = new HashSet<>();
        Set<String> parsedIgnoredTypes = new HashSet<>();
        parseRules(ignoredEvents, parsedIgnoredExact, parsedIgnoredTypes);

        this.acceptAll = wildcard;
        this.acceptedExact = Set.copyOf(parsedAcceptedExact);
        this.acceptedTypes = Set.copyOf(parsedAcceptedTypes);
        this.ignoredExact = Set.copyOf(parsedIgnoredExact);
        this.ignoredTypes = Set.copyOf(parsedIgnoredTypes);
    }

    @Override
    public FilterDecision evaluate(String eventType, int schemaVersion) {
        if (eventType == null || eventType.isBlank() || schemaVersion < 1) {
            return FilterDecision.REJECT;
        }
        String normalizedType = eventType.trim();
        String exactKey = normalizedType + VERSION_SEPARATOR + schemaVersion;
        if (acceptAll) {
            return FilterDecision.ACCEPT;
        }
        if (acceptedExact.contains(exactKey) || acceptedTypes.contains(normalizedType)) {
            return FilterDecision.ACCEPT;
        }
        if (ignoredExact.contains(exactKey) || ignoredTypes.contains(normalizedType)) {
            return FilterDecision.SKIP;
        }
        return FilterDecision.REJECT;
    }

    private static boolean parseRules(
            List<String> entries,
            Set<String> exactTargets,
            Set<String> typeTargets
    ) {
        boolean wildcardFound = false;
        if (entries == null) {
            return false;
        }
        for (String entry : entries) {
            if (entry == null) {
                continue;
            }
            String trimmed = entry.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (WILDCARD.equals(trimmed)) {
                wildcardFound = true;
                continue;
            }
            if (trimmed.contains(VERSION_SEPARATOR)) {
                exactTargets.add(trimmed);
            } else {
                typeTargets.add(trimmed);
            }
        }
        return wildcardFound;
    }
}
