package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.model.write.CreateStorefrontMediaUploadCommand;
import com.merchant.application.model.write.StorefrontMediaUploadResult;
import com.merchant.application.port.outbound.StorefrontMediaStoragePort;
import com.merchant.application.port.outbound.StorefrontMediaStoragePort.PresignedMediaUpload;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.enums.StorefrontStatus;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.policy.StorefrontMediaPolicy;
import com.merchant.domain.policy.StorefrontOwnershipPolicy;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.valueobject.StorefrontBranding;
import com.merchant.domain.valueobject.StorefrontMediaKey;
import com.merchant.domain.valueobject.StorefrontMediaType;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateStorefrontMediaUploadServiceTest {
    private static final Instant NOW = Instant.parse("2026-09-17T00:00:00Z");

    @Mock
    private StorefrontRepository storefronts;
    @Mock
    private StorefrontMediaStoragePort mediaStorage;
    @Mock
    private IdGenerator idGenerator;

    private CreateStorefrontMediaUploadService service;

    @BeforeEach
    void setUp() {
        service = new CreateStorefrontMediaUploadService(
                storefronts,
                mediaStorage,
                new StorefrontOwnershipPolicy(),
                new StorefrontMediaPolicy(),
                idGenerator
        );
    }

    @Test
    void execute_withValidLogo_shouldReturnPresignedUpload() {
        Id merchantId = new CommonId("merchant-1");
        Id storefrontId = new CommonId("sf-1");
        Id objectId = new CommonId("obj-1");
        Storefront storefront = new Storefront(
                storefrontId,
                merchantId,
                new StorefrontName("Shop"),
                new StorefrontSlug("shop"),
                StorefrontBranding.empty(),
                StorefrontStatus.ACTIVE,
                true,
                null,
                List.of(),
                NOW,
                NOW,
                1
        );
        StorefrontMediaKey expectedKey = StorefrontMediaKey.forAsset(
                merchantId, storefrontId, StorefrontMediaType.LOGO, objectId, ".png");
        when(storefronts.findById(storefrontId)).thenReturn(Optional.of(storefront));
        when(idGenerator.generateId()).thenReturn(objectId);
        when(mediaStorage.createPresignedUpload(eq(expectedKey), eq("image/png"), eq(1024L)))
                .thenReturn(new PresignedMediaUpload(
                        "https://s3.example.com/upload",
                        "PUT",
                        Map.of("Content-Type", "image/png"),
                        expectedKey.value(),
                        NOW.plusSeconds(900)
                ));

        CreateStorefrontMediaUploadCommand command = new CreateStorefrontMediaUploadCommand(
                merchantId, storefrontId, "logo", "logo.png", "image/png", 1024L
        );

        StorefrontMediaUploadResult result = service.execute(command);

        assertThat(result.storageKey()).isEqualTo(expectedKey.value());
        assertThat(result.method()).isEqualTo("PUT");
    }

    @Test
    void execute_withUnsupportedMediaType_shouldReject() {
        Id merchantId = new CommonId("merchant-1");
        Id storefrontId = new CommonId("sf-1");
        Storefront storefront = Storefront.createDefaultActive(
                storefrontId, merchantId, new StorefrontName("Shop"), new StorefrontSlug("shop"), NOW);
        when(storefronts.findById(storefrontId)).thenReturn(Optional.of(storefront));

        CreateStorefrontMediaUploadCommand command = new CreateStorefrontMediaUploadCommand(
                merchantId, storefrontId, "AVATAR", "avatar.png", "image/png", 1024L
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void execute_withOversizedLogo_shouldReject() {
        Id merchantId = new CommonId("merchant-1");
        Id storefrontId = new CommonId("sf-1");
        Storefront storefront = Storefront.createDefaultActive(
                storefrontId, merchantId, new StorefrontName("Shop"), new StorefrontSlug("shop"), NOW);
        when(storefronts.findById(storefrontId)).thenReturn(Optional.of(storefront));

        CreateStorefrontMediaUploadCommand command = new CreateStorefrontMediaUploadCommand(
                merchantId, storefrontId, "LOGO", "huge.png", "image/png", 3L * 1024L * 1024L
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void execute_withDisallowedMime_shouldReject() {
        Id merchantId = new CommonId("merchant-1");
        Id storefrontId = new CommonId("sf-1");
        Storefront storefront = Storefront.createDefaultActive(
                storefrontId, merchantId, new StorefrontName("Shop"), new StorefrontSlug("shop"), NOW);
        when(storefronts.findById(storefrontId)).thenReturn(Optional.of(storefront));

        CreateStorefrontMediaUploadCommand command = new CreateStorefrontMediaUploadCommand(
                merchantId, storefrontId, "BANNER", "bad.svg", "image/svg+xml", 1024L
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class);
    }
}
