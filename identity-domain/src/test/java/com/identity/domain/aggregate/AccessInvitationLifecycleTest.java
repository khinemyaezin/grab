package com.identity.domain.aggregate;

import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.identity.domain.enums.InvitationStatus;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.Email;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccessInvitationLifecycleTest {

    private static final String TOKEN_HASH_1 = "a".repeat(64);
    private static final String TOKEN_HASH_2 = "b".repeat(64);

    @Test
    void decline_byMatchingRecipient_transitionsToDeclined() {
        Instant now = Instant.parse("2026-12-21T00:00:00Z");
        AccessInvitation invitation = pendingInvitation(now);

        invitation.decline(new CommonId("usr-2"), new Email("STAFF@SHOP.COM"), now.plusSeconds(60));

        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.DECLINED);
    }

    @Test
    void decline_byDifferentEmail_isRejected() {
        Instant now = Instant.parse("2026-12-21T00:00:00Z");
        AccessInvitation invitation = pendingInvitation(now);

        assertThatThrownBy(() -> invitation.decline(
                new CommonId("usr-other"),
                new Email("other@shop.com"),
                now.plusSeconds(60)
        ))
                .isInstanceOf(IdentityDomainValidationException.class)
                .satisfies(ex -> assertThat(((IdentityDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(IdentityDomainError.AccessInvitationRecipientMismatch.class));
    }

    @Test
    void resend_rotatesTokenHashAndExtendsExpiration() {
        Instant now = Instant.parse("2026-12-21T00:00:00Z");
        AccessInvitation invitation = pendingInvitation(now);
        Instant nextExpires = now.plusSeconds(604800);

        invitation.resend(TOKEN_HASH_2, nextExpires, now.plusSeconds(120));

        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.PENDING);
        assertThat(invitation.getTokenHash()).isEqualTo(TOKEN_HASH_2);
        assertThat(invitation.getExpiresAt()).isEqualTo(nextExpires);
    }

    @Test
    void resend_afterDeclined_isRejected() {
        Instant now = Instant.parse("2026-12-21T00:00:00Z");
        AccessInvitation invitation = pendingInvitation(now);
        invitation.decline(new CommonId("usr-2"), new Email("staff@shop.com"), now.plusSeconds(60));

        assertThatThrownBy(() -> invitation.resend(TOKEN_HASH_2, now.plusSeconds(3600), now.plusSeconds(120)))
                .isInstanceOf(IdentityDomainValidationException.class)
                .satisfies(ex -> assertThat(((IdentityDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(IdentityDomainError.InvalidAccessInvitationStatusTransition.class));
    }

    private AccessInvitation pendingInvitation(Instant now) {
        Id id = new CommonId("inv-1");
        AccessScope scope = AccessScope.from("merchant.account", "mer-1");
        return AccessInvitation.create(
                id,
                new Email("staff@shop.com"),
                "CATALOG_MANAGER",
                scope,
                TOKEN_HASH_1,
                new CommonId("usr-owner"),
                new Email("owner@shop.com"),
                now.plusSeconds(3600),
                now
        );
    }
}
