package com.inventory.application.model.write;

import com.grab.security.core.SecurityManifestPublicationPort.PublicationResult;
import com.grab.framework.cqrs.command.Command;

public record PublishInventorySecurityManifestCommand() implements Command<PublicationResult> {
}
