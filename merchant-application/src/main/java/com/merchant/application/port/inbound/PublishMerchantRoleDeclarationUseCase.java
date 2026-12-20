package com.merchant.application.port.inbound;

import com.grab.security.core.role.RoleDeclarationPublicationPort.PublicationResult;
import com.merchant.application.model.write.PublishMerchantRoleDeclarationCommand;

public interface PublishMerchantRoleDeclarationUseCase {
    PublicationResult execute(PublishMerchantRoleDeclarationCommand command);
}
