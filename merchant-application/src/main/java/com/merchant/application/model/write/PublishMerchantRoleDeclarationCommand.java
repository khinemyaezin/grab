package com.merchant.application.model.write;

import com.grab.security.core.role.RoleDeclarationPublicationPort.PublicationResult;
import com.grab.framework.cqrs.command.Command;

public record PublishMerchantRoleDeclarationCommand() implements Command<PublicationResult> {
}
