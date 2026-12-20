package com.grab.redpanda.adapter.consumer;

import com.grab.framework.messaging.consumer.BrokerMessageFilter;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ConfiguredBrokerMessageFilter implements BrokerMessageFilter {

    private static final String WILDCARD = "*";
    private static final String VERSION_SEPARATOR = ":";

    private final boolean acceptAll;
    private final Set<String> acceptedExact;
    private final Set<String> acceptedTypes;
    private final Set<String> ignoredExact;
    private final Set<String> ignoredTypes;

    public ConfiguredBrokerMessageFilter(
            List<String> subscribedEvents,
            List<String> ignoredEvents
    ) {
        Set<String> parsedAcceptedExact = new HashSet<>();
        Set<String> parsedAcceptedTypes = new HashSet<>();
        boolean wildcard = parseRules(subscribedEvents, parsedAcceptedExact, parsedAcceptedTypes);

        Set<String> parsedIgnoredExact = new HashSet<>();
        Set<String> parsedIgnoredTypes = new HashSet<>();
        boolean ignoreWildcard = parseRules(ignoredEvents, parsedIgnoredExact, parsedIgnoredTypes);
        if (ignoreWildcard) {
            throw new IllegalArgumentException("ignoredEvents must not contain wildcard '*'");
        }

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
        if (ignoredExact.contains(exactKey) || ignoredTypes.contains(normalizedType)) {
            return FilterDecision.SKIP;
        }
        if (acceptAll) {
            return FilterDecision.ACCEPT;
        }
        if (acceptedExact.contains(exactKey) || acceptedTypes.contains(normalizedType)) {
            return FilterDecision.ACCEPT;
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
            int separatorIndex = trimmed.indexOf(VERSION_SEPARATOR);
            if (separatorIndex >= 0) {
                String normalizedExact = parseExactRule(trimmed, separatorIndex);
                exactTargets.add(normalizedExact);
            } else {
                typeTargets.add(trimmed);
            }
        }
        return wildcardFound;
    }

    private static String parseExactRule(String entry, int separatorIndex) {
        int nextSeparator = entry.indexOf(VERSION_SEPARATOR, separatorIndex + 1);
        if (nextSeparator >= 0) {
            throw new IllegalArgumentException("Invalid event rule syntax: " + entry);
        }
        String rawType = entry.substring(0, separatorIndex);
        String eventType = rawType.trim();
        String rawVersion = entry.substring(separatorIndex + 1);
        String versionText = rawVersion.trim();
        if (eventType.isEmpty() || versionText.isEmpty()) {
            throw new IllegalArgumentException("Invalid event rule syntax: " + entry);
        }
        int version = parsePositiveVersion(versionText, entry);
        return eventType + VERSION_SEPARATOR + version;
    }

    private static int parsePositiveVersion(String versionText, String entry) {
        try {
            int version = Integer.parseInt(versionText);
            if (version < 1) {
                throw new IllegalArgumentException("Event rule version must be positive: " + entry);
            }
            return version;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid event rule version: " + entry, exception);
        }
    }
}
