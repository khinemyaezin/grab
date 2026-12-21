package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.CreateStorefrontMediaUploadCommand;
import com.merchant.application.model.write.StorefrontMediaUploadResult;
import com.merchant.application.port.inbound.CreateStorefrontMediaUploadUseCase;
import com.merchant.application.port.outbound.StorefrontMediaStoragePort;
import com.merchant.application.port.outbound.StorefrontMediaStoragePort.PresignedMediaUpload;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.policy.StorefrontMediaPolicy;
import com.merchant.domain.policy.StorefrontOwnershipPolicy;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.valueobject.StorefrontMediaKey;
import com.merchant.domain.valueobject.StorefrontMediaType;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateStorefrontMediaUploadService implements CreateStorefrontMediaUploadUseCase {

    private final StorefrontRepository storefronts;
    private final StorefrontMediaStoragePort mediaStorage;
    private final StorefrontOwnershipPolicy ownershipPolicy;
    private final StorefrontMediaPolicy mediaPolicy;
    private final IdGenerator ids;

    @Override
    public StorefrontMediaUploadResult execute(CreateStorefrontMediaUploadCommand command) {
        Id merchantId = command.merchantId();
        Storefront storefront = storefronts.findById(command.storefrontId())
                .orElseThrow(() -> new MerchantServiceException(
                        new MerchantServiceError.StorefrontNotFound(command.storefrontId().getValue()),
                        "Storefront not found"
                ));
        ownershipPolicy.requireOwned(storefront, merchantId);
        storefront.requireEditable();

        StorefrontMediaType mediaType = mediaPolicy.parseMediaType(command.mediaType());
        mediaPolicy.requireValidUpload(
                mediaType,
                command.filename(),
                command.contentType(),
                command.sizeBytes()
        );

        StorefrontMediaKey storageKey = StorefrontMediaKey.forAsset(
                merchantId,
                storefront.getId(),
                mediaType,
                ids.generateId(),
                mediaPolicy.sanitizedExtension(command.filename(), command.contentType())
        );
        PresignedMediaUpload upload = mediaStorage.createPresignedUpload(
                storageKey,
                command.contentType(),
                command.sizeBytes()
        );
        return new StorefrontMediaUploadResult(
                upload.url(),
                upload.method(),
                upload.requiredHeaders(),
                upload.storageKey(),
                upload.expiresAt()
        );
    }
}
