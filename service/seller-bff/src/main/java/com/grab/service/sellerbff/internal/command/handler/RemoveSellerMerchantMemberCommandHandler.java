package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.RemoveSellerMerchantMemberCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantMemberOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerOidcProviderOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerSessionRevocationOutboundPort;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class RemoveSellerMerchantMemberCommandHandler
        implements CommandHandler<RemoveSellerMerchantMemberCommand, MerchantMemberOutboundResult> {

    private final SellerMerchantOutboundPort outboundPort;
    private final SellerSessionRevocationOutboundPort sessionRevocationPort;
    private final SellerOidcProviderOutboundPort oidcProviderPort;

    public RemoveSellerMerchantMemberCommandHandler(SellerMerchantOutboundPort outboundPort) {
        this(outboundPort, null, null);
    }

    @Autowired
    public RemoveSellerMerchantMemberCommandHandler(
            SellerMerchantOutboundPort outboundPort,
            SellerSessionRevocationOutboundPort sessionRevocationPort,
            SellerOidcProviderOutboundPort oidcProviderPort) {
        this.outboundPort = outboundPort;
        this.sessionRevocationPort = sessionRevocationPort;
        this.oidcProviderPort = oidcProviderPort;
    }

    @Override
    public MerchantMemberOutboundResult handle(RemoveSellerMerchantMemberCommand command) {
        MerchantMemberOutboundResult result = outboundPort.removeMember(
                command.merchantId(),
                command.memberId(),
                command.actorId()
        );
        if (result != null && result.userId() != null) {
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
    public Class<RemoveSellerMerchantMemberCommand> getCommandType() {
        return RemoveSellerMerchantMemberCommand.class;
    }
}
