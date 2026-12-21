package com.grab.service.account.merchant.internal.adapter.outbound.storage;

import com.grab.framework.storage.FileStoragePort;
import com.grab.framework.storage.PresignedUpload;
import com.grab.framework.storage.StorageAccess;
import com.grab.framework.storage.UploadRequest;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.merchant.application.port.outbound.StorefrontMediaStoragePort;
import com.merchant.domain.valueobject.StorefrontMediaKey;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

@Component
public class StorefrontMediaStorageAdapter implements StorefrontMediaStoragePort {

    private final FileStoragePort fileStoragePort;

    public StorefrontMediaStorageAdapter(FileStoragePort fileStoragePort) {
        this.fileStoragePort = fileStoragePort;
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public PresignedMediaUpload createPresignedUpload(StorefrontMediaKey key, String contentType, long sizeBytes) {
        PresignedUpload upload = fileStoragePort.createPresignedUpload(
                new UploadRequest(key.value(), contentType, sizeBytes, StorageAccess.PUBLIC));
        return new PresignedMediaUpload(
                upload.url(),
                upload.method(),
                upload.requiredHeaders(),
                upload.storageKey(),
                upload.expiresAt()
        );
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public boolean objectExists(StorefrontMediaKey key) {
        return fileStoragePort.objectExists(key.value());
    }

    @Override
    public String resolvePublicUrl(StorefrontMediaKey key) {
        return fileStoragePort.resolvePublicUrl(key.value());
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public void delete(StorefrontMediaKey key) {
        fileStoragePort.delete(key.value());
    }
}
