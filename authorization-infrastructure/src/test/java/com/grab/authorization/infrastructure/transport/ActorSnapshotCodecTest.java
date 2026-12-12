package com.grab.authorization.infrastructure.transport;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.framework.security.AccessContext;
import com.grab.framework.security.AuthenticatedActor;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ActorSnapshotCodecTest {

    private final ActorSnapshotCodec codec = new ActorSnapshotCodec();

    @Test
    void roundTripsActorWithAndWithoutAccessContext() {
        AuthenticatedActor withContext = new AuthenticatedActor(
                "plat-1",
                "http://localhost:9000",
                "sub-1",
                "seller@grab.test",
                Set.of("MERCHANT_OWNER"),
                Set.of("INVENTORY_WRITE", "CATALOG_READ"),
                new AccessContext("assign-1", "merchant.account", "mer-9"),
                4L
        );

        String encoded = codec.encode(withContext);
        AuthenticatedActor decoded = codec.decode(encoded);
        assertThat(decoded).isEqualTo(withContext);

        AuthenticatedActor withoutContext = new AuthenticatedActor(
                "plat-2",
                "http://localhost:9000",
                "sub-2",
                "new@grab.test",
                Set.of(),
                Set.of(),
                null,
                0L
        );
        String encodedWithoutContext = codec.encode(withoutContext);
        assertThat(codec.decode(encodedWithoutContext)).isEqualTo(withoutContext);
    }

    @Test
    void rejectsBlankMalformedAndIncompletePayloads() {
        assertThatThrownBy(() -> codec.decode(" "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> codec.decode("not-valid-base64!!!"))
                .isInstanceOf(IllegalArgumentException.class);

        String notJson = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("plain-text".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> codec.decode(notJson))
                .isInstanceOf(IllegalArgumentException.class);

        String missingFields = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"issuer\":\"http://localhost:9000\"}".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> codec.decode(missingFields))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("platformUserId");

        String nullAuthority = encodeRawJson(
                "{\"platformUserId\":\"p1\",\"issuer\":\"iss\",\"subject\":\"sub\",\"email\":\"e@t.com\",\"authorities\":[\"READ\",null]}");
        assertThatThrownBy(() -> codec.decode(nullAuthority))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("authorities");

        String negativeVersion = encodeRawJson(
                "{\"platformUserId\":\"p1\",\"issuer\":\"iss\",\"subject\":\"sub\",\"email\":\"e@t.com\",\"authenticationVersion\":-1}");
        assertThatThrownBy(() -> codec.decode(negativeVersion))
                .isInstanceOf(IllegalArgumentException.class);

        String blankContextScopeKey = encodeRawJson(
                "{\"platformUserId\":\"p1\",\"issuer\":\"iss\",\"subject\":\"sub\",\"email\":\"e@t.com\",\"accessContext\":{\"assignmentId\":\"a1\",\"scopeKey\":\" \",\"scopeId\":\"mer-1\"}}");
        assertThatThrownBy(() -> codec.decode(blankContextScopeKey))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("accessContext.scopeKey");
    }

    @Test
    void ignoresUnknownJsonPropertiesEvenWithStrictInjectedObjectMapper() {
        ActorSnapshotCodec strictCodec = new ActorSnapshotCodec(new ObjectMapper());
        String encoded = encodeRawJson(
                "{\"platformUserId\":\"p1\",\"issuer\":\"iss\",\"subject\":\"sub\",\"email\":\"e@t.com\","
                        + "\"futureField\":\"ignored\","
                        + "\"accessContext\":{\"assignmentId\":\"a1\",\"scopeKey\":\"merchant.account\",\"scopeId\":\"mer-9\",\"extra\":true},"
                        + "\"authenticationVersion\":5}");

        AuthenticatedActor actor = strictCodec.decode(encoded);

        assertThat(actor.platformUserId()).isEqualTo("p1");
        assertThat(actor.authenticationVersion()).isEqualTo(5L);
        assertThat(actor.accessContext()).isEqualTo(new AccessContext("a1", "merchant.account", "mer-9"));
    }

    private static String encodeRawJson(String json) {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
