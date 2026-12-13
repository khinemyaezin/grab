package com.grab.security.core;

import java.time.Instant;

public record SecurityManifestBacklogView(Long pendingCount, Instant oldestOccurredAt) {
}
