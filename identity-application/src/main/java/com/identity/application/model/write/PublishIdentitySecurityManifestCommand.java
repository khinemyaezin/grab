package com.identity.application.model.write;

import com.grab.security.core.SecurityManifestPublicationPort.PublicationResult;
import com.grab.framework.cqrs.command.Command;

public record PublishIdentitySecurityManifestCommand() implements Command<PublicationResult> {
}
