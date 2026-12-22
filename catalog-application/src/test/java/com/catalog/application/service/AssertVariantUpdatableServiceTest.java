package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.read.AssertVariantUpdatableQuery;
import com.catalog.application.model.read.AssertVariantUpdatableResult;
import com.catalog.application.model.read.ProductDetailView;
import com.catalog.application.model.read.ProductPublicationView;
import com.catalog.application.port.outbound.ProductQueryPort;
import com.catalog.domain.valueobject.ProductStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssertVariantUpdatableServiceTest {

    private static final String MERCHANT_ID = "merch-1";
    private static final String PRODUCT_ID = "prod-1";
    private static final String VARIANT_ID = "var-1";

    @Mock
    private ProductQueryPort productQueryPort;

    private AssertVariantUpdatableService service;

    @BeforeEach
    void setUp() {
        this.service = new AssertVariantUpdatableService(productQueryPort);
    }

    @Test
    void execute_validActiveVariant_returnsCurrentSnapshotAndDistinctChannels() {
        ProductDetailView product = productWithVariant("ACTIVE", "OLD-SKU", false);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID))
                .thenReturn(Optional.of(product));
        when(productQueryPort.isSkuTaken(MERCHANT_ID, "NEW-SKU", VARIANT_ID)).thenReturn(false);
        when(productQueryPort.findPublicationsByProductIds(List.of(PRODUCT_ID))).thenReturn(List.of(
                new ProductPublicationView(PRODUCT_ID, VARIANT_ID, "ch-1"),
                new ProductPublicationView(PRODUCT_ID, VARIANT_ID, "ch-2"),
                new ProductPublicationView(PRODUCT_ID, VARIANT_ID, "ch-1"),
                new ProductPublicationView(PRODUCT_ID, "other-var", "ch-3")
        ));

        AssertVariantUpdatableQuery query = new AssertVariantUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                VARIANT_ID,
                "NEW-SKU",
                null,
                null
        );
        AssertVariantUpdatableResult result = service.execute(query);

        assertThat(result.productId()).isEqualTo(PRODUCT_ID);
        assertThat(result.variantId()).isEqualTo(VARIANT_ID);
        assertThat(result.currentSku()).isEqualTo("OLD-SKU");
        assertThat(result.currentManageInventory()).isFalse();
        assertThat(result.publishedSalesChannelIds()).containsExactly("ch-1", "ch-2");
    }

    @Test
    void execute_unchangedSku_skipsSkuUniquenessCheck() {
        ProductDetailView product = productWithVariant("ACTIVE", "SAME-SKU", true);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID))
                .thenReturn(Optional.of(product));
        when(productQueryPort.findPublicationsByProductIds(List.of(PRODUCT_ID))).thenReturn(List.of());

        AssertVariantUpdatableQuery query = new AssertVariantUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                VARIANT_ID,
                "same-sku",
                null,
                null
        );
        AssertVariantUpdatableResult result = service.execute(query);

        verify(productQueryPort, never()).isSkuTaken(anyString(), anyString(), anyString());
        assertThat(result.currentManageInventory()).isTrue();
        assertThat(result.publishedSalesChannelIds()).isEmpty();
    }

    @Test
    void execute_missingProduct_throwsProductNotFound() {
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID))
                .thenReturn(Optional.empty());

        AssertVariantUpdatableQuery query = new AssertVariantUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                VARIANT_ID,
                "NEW-SKU",
                null,
                null
        );

        assertThatThrownBy(() -> service.execute(query))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> {
                    CatalogServiceException catalogEx = (CatalogServiceException) ex;
                    assertThat(catalogEx.getMessageSource()).isInstanceOf(CatalogServiceError.ProductNotFound.class);
                });
    }

    @Test
    void execute_missingVariant_throwsVariantNotFound() {
        ProductDetailView product = productWithVariant("ACTIVE", "SKU-1", false);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID))
                .thenReturn(Optional.of(product));

        AssertVariantUpdatableQuery query = new AssertVariantUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                "missing-var",
                "NEW-SKU",
                null,
                null
        );

        assertThatThrownBy(() -> service.execute(query))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> {
                    CatalogServiceException catalogEx = (CatalogServiceException) ex;
                    assertThat(catalogEx.getMessageSource()).isInstanceOf(CatalogServiceError.VariantNotFound.class);
                });
    }

    @Test
    void execute_deletedVariant_throwsVariantDeletedCannotUpdate() {
        ProductDetailView product = productWithVariant("DELETED", "OLD-SKU", false);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID))
                .thenReturn(Optional.of(product));

        AssertVariantUpdatableQuery query = new AssertVariantUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                VARIANT_ID,
                "NEW-SKU",
                null,
                null
        );

        assertThatThrownBy(() -> service.execute(query))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> {
                    CatalogServiceException catalogEx = (CatalogServiceException) ex;
                    assertThat(catalogEx.getMessageSource()).isInstanceOf(CatalogServiceError.VariantDeletedCannotUpdate.class);
                });
    }

    @Test
    void execute_takenSku_throwsSkuAlreadyExists() {
        ProductDetailView product = productWithVariant("ACTIVE", "OLD-SKU", false);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID))
                .thenReturn(Optional.of(product));
        when(productQueryPort.isSkuTaken(MERCHANT_ID, "TAKEN-SKU", VARIANT_ID)).thenReturn(true);

        AssertVariantUpdatableQuery query = new AssertVariantUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                VARIANT_ID,
                "TAKEN-SKU",
                null,
                null
        );

        assertThatThrownBy(() -> service.execute(query))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> {
                    CatalogServiceException catalogEx = (CatalogServiceException) ex;
                    assertThat(catalogEx.getMessageSource()).isInstanceOf(CatalogServiceError.SkuAlreadyExists.class);
                });
    }

    private static ProductDetailView productWithVariant(
            String variantStatus,
            String sku,
            boolean manageInventory
    ) {
        ProductDetailView.VariantView variant = new ProductDetailView.VariantView(
                VARIANT_ID,
                sku,
                null,
                variantStatus,
                manageInventory,
                0L,
                List.of(),
                null,
                List.of()
        );
        return new ProductDetailView(
                PRODUCT_ID,
                "Product",
                MERCHANT_ID,
                ProductStatus.ACTIVE,
                "product",
                "NEW",
                null,
                "cat-1",
                false,
                0L,
                List.of(),
                List.of(),
                List.of(variant)
        );
    }
}
