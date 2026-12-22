package com.catalog.application.command.handler;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.write.ProductBeforeSnapshot;
import com.catalog.application.model.write.RestoreProductSnapshotCommand;
import com.catalog.application.service.RestoreProductSnapshotService;
import com.catalog.domain.aggregate.Description;
import com.catalog.domain.aggregate.Product;
import com.catalog.domain.aggregate.ProductMedia;
import com.catalog.domain.aggregate.ProductVariant;
import com.catalog.domain.port.outbound.ProductRepository;
import com.catalog.domain.valueobject.ListingCondition;
import com.catalog.domain.valueobject.ProductMetadata;
import com.catalog.domain.valueobject.ProductStatus;
import com.catalog.domain.valueobject.ProductVariation;
import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestoreProductSnapshotServiceTest {

    private static final Id MERCHANT_ID = new CommonId("merch-1");
    private static final Id PRODUCT_ID = new CommonId("prod-1");
    private static final Id OLD_CAT_ID = new CommonId("cat-old");
    private static final Id NEW_CAT_ID = new CommonId("cat-new");

    @Mock
    private ProductRepository productRepository;

    @Captor
    private ArgumentCaptor<Product> productCaptor;

    private RestoreProductSnapshotService service;

    @BeforeEach
    void setUp() {
        this.service = new RestoreProductSnapshotService(productRepository);
    }

    @Test
    void execute_restoresSnapshotIncludingStatusMediasDescriptionsAndReactivatedVariants() {
        Id varId = new CommonId("var-1");
        ProductVariant existingVar = ProductVariant.create(
                varId,
                "SKU-NEW",
                List.of(new ProductVariation(new CommonId("opt-1"), new CommonId("type-1"))),
                true
        );
        existingVar.markAsDeleted();

        Product current = new Product(
                PRODUCT_ID,
                MERCHANT_ID,
                "New Name",
                NEW_CAT_ID,
                ListingCondition.USED,
                "Light wear",
                ProductStatus.ACTIVE,
                "new-slug",
                List.of(Description.create(new CommonId("d-new"), "n", "t", "new")),
                List.of(new ProductMedia(new CommonId("m-new"), "k-new", "url", "image/jpeg", 0)),
                List.of(existingVar),
                0L
        );
        when(productRepository.find(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(current));

        ProductBeforeSnapshot snapshot = beforeSnapshot(varId.getValue());
        RestoreProductSnapshotCommand command = new RestoreProductSnapshotCommand(
                MERCHANT_ID,
                PRODUCT_ID,
                "New Name",
                NEW_CAT_ID,
                "new-slug",
                snapshot
        );
        service.execute(command);

        verify(productRepository).save(productCaptor.capture());
        Product saved = productCaptor.getValue();
        assertThat(saved.getName()).isEqualTo("Old Name");
        assertThat(saved.getCategoryId()).isEqualTo(OLD_CAT_ID);
        assertThat(saved.getStatus()).isEqualTo(ProductStatus.DRAFT);
        assertThat(saved.getSlug()).isEqualTo("old-slug");
        assertThat(saved.findVariantById(varId))
                .isPresent()
                .hasValueSatisfying(variant -> {
                    assertThat(variant.getSku()).isEqualTo("SKU-OLD");
                    assertThat(variant.isActive()).isTrue();
                    assertThat(variant.isManageInventory()).isFalse();
                });
    }

    @Test
    void execute_alreadyRestored_isIdempotentNoOp() {
        Id varId = new CommonId("var-1");
        ProductVariant oldVar = ProductVariant.create(
                varId,
                "SKU-OLD",
                List.of(new ProductVariation(new CommonId("opt-1"), new CommonId("type-1"))),
                false
        );
        Product current = new Product(
                PRODUCT_ID,
                MERCHANT_ID,
                "Old Name",
                OLD_CAT_ID,
                ListingCondition.NEW,
                null,
                ProductStatus.DRAFT,
                "old-slug",
                List.of(Description.create(new CommonId("d-old"), "overview", "Overview", "Old body")),
                List.of(new ProductMedia(new CommonId("m-old"), "k-old", "https://cdn/old.jpg", "image/jpeg", 0)),
                List.of(oldVar),
                0L
        );
        when(productRepository.find(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(current));

        RestoreProductSnapshotCommand command = new RestoreProductSnapshotCommand(
                MERCHANT_ID,
                PRODUCT_ID,
                "New Name",
                NEW_CAT_ID,
                "new-slug",
                beforeSnapshot(varId.getValue())
        );
        service.execute(command);

        verify(productRepository, never()).save(any());
    }

    @Test
    void execute_concurrentMetadataModification_throwsProductUpdateConflict() {
        Id varId = new CommonId("var-1");
        Product current = new Product(
                PRODUCT_ID,
                MERCHANT_ID,
                "Concurrent Name",
                NEW_CAT_ID,
                ListingCondition.NEW,
                null,
                ProductStatus.ACTIVE,
                "new-slug",
                List.of(),
                List.of(),
                List.of(),
                0L
        );
        current.updateMetadata(new ProductMetadata("Concurrent Name", NEW_CAT_ID, ListingCondition.NEW, null, "new-slug"));
        when(productRepository.find(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(current));

        RestoreProductSnapshotCommand command = new RestoreProductSnapshotCommand(
                MERCHANT_ID,
                PRODUCT_ID,
                "Expected New Name",
                NEW_CAT_ID,
                "new-slug",
                beforeSnapshot(varId.getValue())
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> {
                    CatalogServiceException catalogEx = (CatalogServiceException) ex;
                    assertThat(catalogEx.getMessageSource())
                            .isInstanceOf(CatalogServiceError.ProductUpdateConflict.class);
                });
        verify(productRepository, never()).save(any());
    }

    private static ProductBeforeSnapshot beforeSnapshot(String variantId) {
        return new ProductBeforeSnapshot(
                "Old Name",
                OLD_CAT_ID.getValue(),
                "NEW",
                null,
                "DRAFT",
                "old-slug",
                List.of(new ProductBeforeSnapshot.DescriptionSnapshot("d-old", "overview", "Overview", "Old body")),
                List.of(new ProductBeforeSnapshot.MediaSnapshot(
                        "m-old",
                        "k-old",
                        "https://cdn/old.jpg",
                        "image/jpeg",
                        0
                )),
                List.of(new ProductBeforeSnapshot.VariantSnapshot(
                        variantId,
                        "SKU-OLD",
                        null,
                        "ACTIVE",
                        false,
                        List.of(new ProductBeforeSnapshot.VariationSnapshot("type-1", "opt-1")),
                        List.of(),
                        null
                ))
        );
    }
}
