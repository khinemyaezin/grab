package com.grab.service.account.merchant.internal.adapter.outbound.storage;

import com.grab.framework.id.impl.CommonId;
import com.grab.framework.storage.FileStoragePort;
import com.merchant.domain.valueobject.StorefrontMediaKey;
import com.merchant.domain.valueobject.StorefrontMediaType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class StorefrontMediaStorageAdapterTest {

    @Mock
    private FileStoragePort fileStoragePort;

    @Test
    void delete_delegatesToFileStoragePortAndPropagatesFailuresForOutboxRetry() {
        StorefrontMediaStorageAdapter adapter = new StorefrontMediaStorageAdapter(fileStoragePort);
        StorefrontMediaKey key = StorefrontMediaKey.forAsset(
                new CommonId("mer-1"),
                new CommonId("sf-1"),
                StorefrontMediaType.LOGO,
                new CommonId("obj-1"),
                ".png"
        );

        adapter.delete(key);
        verify(fileStoragePort).delete(key.value());

        doThrow(new IllegalStateException("s3 unavailable")).when(fileStoragePort).delete(key.value());
        assertThatThrownBy(() -> adapter.delete(key))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("s3 unavailable");
    }
}
