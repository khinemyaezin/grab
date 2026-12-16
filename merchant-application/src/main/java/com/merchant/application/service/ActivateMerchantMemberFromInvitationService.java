package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.merchant.application.model.write.ActivateMerchantMemberFromInvitationCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.port.inbound.ActivateMerchantMemberFromInvitationUseCase;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.valueobject.MerchantRole;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Optional;

@RequiredArgsConstructor
public class ActivateMerchantMemberFromInvitationService implements ActivateMerchantMemberFromInvitationUseCase {
    private final MerchantMemberRepository members;
    private final IdGenerator ids;

    @Override
    public MerchantMemberResult execute(ActivateMerchantMemberFromInvitationCommand command) {
        Id merchantId = command.merchantId();
        Id userId = command.userId();
        MerchantRole role = MerchantRole.of(command.roleCode());
        Instant now = command.acceptedAt() != null ? command.acceptedAt() : Instant.now();

        Optional<MerchantMember> existingOptional = members.findByMerchantIdAndUserId(merchantId, userId);
        if (existingOptional.isPresent()) {
            MerchantMember existing = existingOptional.get();
            if (existing.isActive()) {
                return MerchantMemberResult.from(existing);
            }
            if (existing.isRemoved()) {
                existing.reactivateFromInvitation(role, command.invitedBy(), now);
                MerchantMember reactivated = members.save(existing);
                return MerchantMemberResult.from(reactivated);
            }
            existing.accept(userId, now);
            MerchantMember accepted = members.save(existing);
            return MerchantMemberResult.from(accepted);
        }

        Id memberId = ids.generateId();
        MerchantMember created = MerchantMember.activateFromInvitation(
                memberId,
                merchantId,
                userId,
                role,
                command.invitedBy(),
                now
        );
        MerchantMember saved = members.save(created);
        return MerchantMemberResult.from(saved);
    }
}
