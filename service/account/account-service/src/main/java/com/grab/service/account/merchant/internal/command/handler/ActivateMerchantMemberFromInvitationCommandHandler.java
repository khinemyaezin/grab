package com.grab.service.account.merchant.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.merchant.application.model.write.ActivateMerchantMemberFromInvitationCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.port.inbound.ActivateMerchantMemberFromInvitationUseCase;
import org.springframework.stereotype.Component;

@Component
public class ActivateMerchantMemberFromInvitationCommandHandler
        implements CommandHandler<ActivateMerchantMemberFromInvitationCommand, MerchantMemberResult> {

    private final ActivateMerchantMemberFromInvitationUseCase useCase;

    public ActivateMerchantMemberFromInvitationCommandHandler(
            ActivateMerchantMemberFromInvitationUseCase useCase
    ) {
        this.useCase = useCase;
    }

    @Override
    @MerchantTransactional
    public MerchantMemberResult handle(ActivateMerchantMemberFromInvitationCommand command) {
        return useCase.execute(command);
    }

    @Override
    public Class<ActivateMerchantMemberFromInvitationCommand> getCommandType() {
        return ActivateMerchantMemberFromInvitationCommand.class;
    }
}
