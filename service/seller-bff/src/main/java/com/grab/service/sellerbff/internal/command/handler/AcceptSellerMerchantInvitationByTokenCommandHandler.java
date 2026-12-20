package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.AcceptSellerMerchantInvitationByTokenCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantMemberOutboundResult;
import org.springframework.stereotype.Component;

@Component
public class AcceptSellerMerchantInvitationByTokenCommandHandler
        implements CommandHandler<AcceptSellerMerchantInvitationByTokenCommand, MerchantMemberOutboundResult> {

    private final SellerMerchantOutboundPort outboundPort;

    public AcceptSellerMerchantInvitationByTokenCommandHandler(SellerMerchantOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public MerchantMemberOutboundResult handle(AcceptSellerMerchantInvitationByTokenCommand command) {
        return outboundPort.acceptInvitationByToken(command.invitationId(), command.acceptanceToken());
    }

    @Override
    public Class<AcceptSellerMerchantInvitationByTokenCommand> getCommandType() {
        return AcceptSellerMerchantInvitationByTokenCommand.class;
    }
}
