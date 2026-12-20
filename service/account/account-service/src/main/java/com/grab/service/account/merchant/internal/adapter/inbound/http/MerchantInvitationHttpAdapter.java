package com.grab.service.account.merchant.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.AcceptMerchantInvitationHttpMapper;
import com.grab.service.contract.http.account.merchant.AcceptMerchantInvitationHttpRequest;
import com.grab.service.contract.http.account.merchant.MemberHttpResponse;
import com.merchant.application.model.write.AcceptMerchantMemberInvitationCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/merchants/invitations")
public class MerchantInvitationHttpAdapter {

    private final CommandBus commandBus;
    private final AcceptMerchantInvitationHttpMapper acceptInvitationMapper;

    public MerchantInvitationHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            AcceptMerchantInvitationHttpMapper acceptInvitationMapper
    ) {
        this.commandBus = commandBus;
        this.acceptInvitationMapper = acceptInvitationMapper;
    }

    @PostMapping("/accept")
    public ResponseEntity<MemberHttpResponse> acceptInvitation(
            @RequestBody AcceptMerchantInvitationHttpRequest request,
            @AuthenticationPrincipal AuthenticatedActor actor
    ) {
        AcceptMerchantMemberInvitationCommand command = acceptInvitationMapper.toCommand(
                request,
                actor.platformUserId(),
                actor.email()
        );
        MerchantMemberResult result = commandBus.dispatch(command);
        MemberHttpResponse response = acceptInvitationMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }
}
