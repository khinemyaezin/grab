package com.grab.authorization.infrastructure.transport;

import com.grab.authorization.infrastructure.security.ActorAuthenticationToken;
import com.grab.framework.messaging.exception.InvalidBrokerMessageException;
import com.grab.framework.security.AccessContext;
import com.grab.framework.security.AuthenticatedActor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityContextMessagingRunnerTest {

    private final ActorSnapshotCodec codec = new ActorSnapshotCodec();
    private final SecurityContextMessagingRunner runner = new SecurityContextMessagingRunner(codec);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void bindsActorDuringExecutionAndClearsInFinallyEvenOnException() {
        AuthenticatedActor actor = new AuthenticatedActor(
                "plat-1",
                "http://localhost:9000",
                "sub-1",
                "seller@grab.test",
                Set.of("MERCHANT_OWNER"),
                Set.of("INVENTORY_WRITE"),
                new AccessContext("assign-1", "merchant.account", "mer-9"),
                1L
        );
        String encoded = codec.encode(actor);
        AtomicReference<AuthenticatedActor> observed = new AtomicReference<>();

        assertThatThrownBy(() -> runner.runWithActor(encoded, () -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            assertThat(authentication).isInstanceOf(ActorAuthenticationToken.class);
            ActorAuthenticationToken token = (ActorAuthenticationToken) authentication;
            observed.set(token.actor());
            assertThat(token.bearerToken()).isEmpty();
            throw new IllegalStateException("simulated failure");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(observed.get()).isEqualTo(actor);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void restoresPreviousSecurityContextWhenNested() {
        AuthenticatedActor outerActor = new AuthenticatedActor(
                "plat-outer",
                "http://localhost:9000",
                "sub-outer",
                "outer@grab.test",
                Set.of(),
                Set.of(),
                null,
                1L
        );
        AuthenticatedActor innerActor = new AuthenticatedActor(
                "plat-inner",
                "http://localhost:9000",
                "sub-inner",
                "inner@grab.test",
                Set.of(),
                Set.of(),
                null,
                2L
        );
        SecurityContext outerContext = SecurityContextHolder.createEmptyContext();
        outerContext.setAuthentication(new ActorAuthenticationToken(outerActor, "outer-token"));
        SecurityContextHolder.setContext(outerContext);

        runner.runWithActor(codec.encode(innerActor), () -> {
            Authentication current = SecurityContextHolder.getContext().getAuthentication();
            assertThat(((ActorAuthenticationToken) current).actor()).isEqualTo(innerActor);
        });

        Authentication restored = SecurityContextHolder.getContext().getAuthentication();
        assertThat(restored).isInstanceOf(ActorAuthenticationToken.class);
        assertThat(((ActorAuthenticationToken) restored).actor()).isEqualTo(outerActor);
    }

    @Test
    void isolatesUnscopedMessageFromPriorSecurityContextAndRestoresAfterwards() {
        AuthenticatedActor priorActor = new AuthenticatedActor(
                "plat-prior",
                "http://localhost:9000",
                "sub-prior",
                "prior@grab.test",
                Set.of(),
                Set.of(),
                null,
                1L
        );
        SecurityContext priorContext = SecurityContextHolder.createEmptyContext();
        priorContext.setAuthentication(new ActorAuthenticationToken(priorActor, "prior-token"));
        SecurityContextHolder.setContext(priorContext);

        runner.runWithActor(null, () ->
                assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull());

        Authentication restored = SecurityContextHolder.getContext().getAuthentication();
        assertThat(restored).isInstanceOf(ActorAuthenticationToken.class);
        assertThat(((ActorAuthenticationToken) restored).actor()).isEqualTo(priorActor);
    }

    @Test
    void rejectsMalformedActorHeaderAsInvalidBrokerMessageException() {
        assertThatThrownBy(() -> runner.runWithActor("not-valid-base64!!!", () -> {
        })).isInstanceOf(InvalidBrokerMessageException.class);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
