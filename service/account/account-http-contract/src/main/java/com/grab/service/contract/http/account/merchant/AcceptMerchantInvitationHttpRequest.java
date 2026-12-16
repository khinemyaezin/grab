package com.grab.service.contract.http.account.merchant;

public record AcceptMerchantInvitationHttpRequest(
        String invitationId,
        String acceptanceToken
) {
}
