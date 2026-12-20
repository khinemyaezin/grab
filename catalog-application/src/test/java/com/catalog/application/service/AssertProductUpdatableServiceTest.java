package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.read.AssertProductUpdatableQuery;
import com.catalog.application.model.read.AssertProductUpdatableResult;
import com.catalog.application.model.read.CategoryView;
import com.catalog.application.model.read.ProductDetailView;
import com.catalog.application.port.outbound.CategoryQueryPort;
import com.catalog.application.port.outbound.ProductQueryPort;
import com.catalog.domain.exception.CatalogDomainError;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssertProductUpdatableServiceTest {

    private static final String MERCHANT_ID = "merch-1";
    private static final String PRODUCT_ID = "prod-1";
    private static final String CATEGORY_ID = "cat-1";

    @Mock
    private ProductQueryPort productQueryPort;

    @Mock
    private CategoryQueryPort categoryQueryPort;

    private AssertProductUpdatableService service;

    @BeforeEach
    void setUp() {
        this.service = new AssertProductUpdatableService(productQueryPort, categoryQueryPort);
    }

    @Test
    void execute_validDraftToActiveTransition_returnsCurrentStatusAndActiveVariants() {
        ProductDetailView product = productWithStatus(ProductStatus.DRAFT);
        CategoryView category = new CategoryView(CATEGORY_ID, "Apparel", null, true, true, true);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));
        when(categoryQueryPort.findViewByIds(List.of(CATEGORY_ID))).thenReturn(List.of(category));

        AssertProductUpdatableResult result = service.execute(
                new AssertProductUpdatableQuery(MERCHANT_ID, PRODUCT_ID, CATEGORY_ID, "ACTIVE")
        );

        assertThat(result.productId()).isEqualTo(PRODUCT_ID);
        assertThat(result.currentStatus()).isEqualTo("DRAFT");
        assertThat(result.variants())
                .containsExactly(
                        new AssertProductUpdatableResult.VariantTrackingInfo("var-1", "SKU-1", true),
                        new AssertProductUpdatableResult.VariantTrackingInfo("var-2", "SKU-2", false)
                );
    }

    @Test
    void execute_missingProduct_throwsProductNotFound() {
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.empty());

        AssertProductUpdatableQuery query = new AssertProductUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                CATEGORY_ID,
                "ACTIVE"
        );

        assertThatThrownBy(() -> service.execute(query))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> {
                    CatalogServiceException catalogEx = (CatalogServiceException) ex;
                    assertThat(catalogEx.getMessageSource()).isInstanceOf(CatalogServiceError.ProductNotFound.class);
                });
    }

    @Test
    void execute_missingCategory_throwsCategoryNotFound() {
        ProductDetailView product = productWithStatus(ProductStatus.DRAFT);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));
        when(categoryQueryPort.findViewByIds(List.of(CATEGORY_ID))).thenReturn(List.of());

        AssertProductUpdatableQuery query = new AssertProductUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                CATEGORY_ID,
                "ACTIVE"
        );

        assertThatThrownBy(() -> service.execute(query))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> {
                    CatalogServiceException catalogEx = (CatalogServiceException) ex;
                    assertThat(catalogEx.getMessageSource()).isInstanceOf(CatalogServiceError.CategoryNotFound.class);
                });
    }

    @Test
    void execute_listingProhibitedCategory_throwsCategoryListingProhibited() {
        ProductDetailView product = productWithStatus(ProductStatus.DRAFT);
        CategoryView prohibited = new CategoryView(CATEGORY_ID, "Restricted", null, true, false, false);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));
        when(categoryQueryPort.findViewByIds(List.of(CATEGORY_ID))).thenReturn(List.of(prohibited));

        AssertProductUpdatableQuery query = new AssertProductUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                CATEGORY_ID,
                "ACTIVE"
        );

        assertThatThrownBy(() -> service.execute(query))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> {
                    CatalogServiceException catalogEx = (CatalogServiceException) ex;
                    assertThat(catalogEx.getMessageSource())
                            .isInstanceOf(CatalogServiceError.CategoryListingProhibited.class);
                });
    }

    @Test
    void execute_illegalStatusTransitionActiveToDraft_throwsInvalidProductStatusTransition() {
        ProductDetailView product = productWithStatus(ProductStatus.ACTIVE);
        CategoryView category = new CategoryView(CATEGORY_ID, "Apparel", null, true, true, true);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));
        when(categoryQueryPort.findViewByIds(List.of(CATEGORY_ID))).thenReturn(List.of(category));

        AssertProductUpdatableQuery query = new AssertProductUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                CATEGORY_ID,
                "DRAFT"
        );

        assertThatThrownBy(() -> service.execute(query))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> {
                    CatalogServiceException catalogEx = (CatalogServiceException) ex;
                    assertThat(catalogEx.getMessageSource())
                            .isInstanceOf(CatalogDomainError.InvalidProductStatusTransition.class);
                });
    }

    @Test
    void execute_invalidStatusEnum_throwsInvalidEnumValue() {
        ProductDetailView product = productWithStatus(ProductStatus.DRAFT);
        CategoryView category = new CategoryView(CATEGORY_ID, "Apparel", null, true, true, true);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));
        when(categoryQueryPort.findViewByIds(List.of(CATEGORY_ID))).thenReturn(List.of(category));

        AssertProductUpdatableQuery query = new AssertProductUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                CATEGORY_ID,
                "UNKNOWN"
        );

        assertThatThrownBy(() -> service.execute(query))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> {
                    CatalogServiceException catalogEx = (CatalogServiceException) ex;
                    assertThat(catalogEx.getMessageSource()).isInstanceOf(CatalogServiceError.InvalidEnumValue.class);
                });
    }

    private static ProductDetailView productWithStatus(ProductStatus status) {
        return new ProductDetailView(
                PRODUCT_ID,
                "Classic Tee",
                MERCHANT_ID,
                status,
                "classic-tee",
                "NEW",
                CATEGORY_ID,
                false,
                List.of(),
                List.of(),
                List.of(
                        new ProductDetailView.VariantView("var-1", "SKU-1", "ACTIVE", true, List.of(), null, List.of()),
                        new ProductDetailView.VariantView("var-2", "SKU-2", "ACTIVE", false, List.of(), null, List.of()),
                        new ProductDetailView.VariantView("var-del", "SKU-DEL", "DELETED", true, List.of(), null, List.of())
                )
        );
    }
}
