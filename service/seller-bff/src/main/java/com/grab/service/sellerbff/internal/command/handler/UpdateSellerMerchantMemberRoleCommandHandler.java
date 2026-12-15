package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.UpdateSellerMerchantMemberRoleCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantMemberOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.UpdateMemberRoleRecord;
import com.grab.service.sellerbff.port.outbound.SellerOidcProviderOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerSessionRevocationOutboundPort;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class UpdateSellerMerchantMemberRoleCommandHandler
        implements CommandHandler<UpdateSellerMerchantMemberRoleCommand, MerchantMemberOutboundResult> {

    private final SellerMerchantOutboundPort outboundPort;
    private final SellerSessionRevocationOutboundPort sessionRevocationPort;
    private final SellerOidcProviderOutboundPort oidcProviderPort;

    public UpdateSellerMerchantMemberRoleCommandHandler(SellerMerchantOutboundPort outboundPort) {
        this(outboundPort, null, null);
    }

    @Autowired
    public UpdateSellerMerchantMemberRoleCommandHandler(
            SellerMerchantOutboundPort outboundPort,
            SellerSessionRevocationOutboundPort sessionRevocationPort,
            SellerOidcProviderOutboundPort oidcProviderPort) {
        this.outboundPort = outboundPort;
        this.sessionRevocationPort = sessionRevocationPort;
        this.oidcProviderPort = oidcProviderPort;
    }

    @Override
    public MerchantMemberOutboundResult handle(UpdateSellerMerchantMemberRoleCommand command) {
        UpdateMemberRoleRecord record = new UpdateMemberRoleRecord(
                command.merchantId(),
                command.memberId(),
                command.actorId(),
                command.newRole()
        );
        MerchantMemberOutboundResult result = outboundPort.updateMemberRole(record);
        if (result != null && result.userId() != null && "ACTIVE".equalsIgnoreCase(result.status())) {
            String merchantId = result.merchantId() != null ? result.merchantId() : command.merchantId();
            if (sessionRevocationPort != null) {
                sessionRevocationPort.evictScopeUserSessions(
                        MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                        merchantId,
                        result.userId()
                );
            }
            if (oidcProviderPort != null) {
                oidcProviderPort.revokeScopeUserAuthorizations(
                        result.userId(),
                        MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                        merchantId
                );
            }
        }
        return result;
    }

    @Override
    public Class<UpdateSellerMerchantMemberRoleCommand> getCommandType() {
        return UpdateSellerMerchantMemberRoleCommand.class;
    }
}
