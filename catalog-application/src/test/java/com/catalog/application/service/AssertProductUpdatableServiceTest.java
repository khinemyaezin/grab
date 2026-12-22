package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.read.AssertProductUpdatableQuery;
import com.catalog.application.model.read.AssertProductUpdatableResult;
import com.catalog.application.model.read.CategoryView;
import com.catalog.application.model.read.ProductDetailView;
import com.catalog.application.port.outbound.CategoryQueryPort;
import com.catalog.application.port.outbound.ProductQueryPort;
import com.catalog.application.port.outbound.SellerListingCapabilityPort;
import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.valueobject.ListingCapability;
import com.catalog.domain.valueobject.ListingRestriction;
import com.catalog.domain.valueobject.ProductStatus;
import com.grab.framework.id.impl.CommonId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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
        this.service = new AssertProductUpdatableService(
                productQueryPort,
                categoryQueryPort,
                new CategoryEligibilityValidator(id -> EnumSet.allOf(ListingCapability.class))
        );
    }

    @Test
    void execute_validDraftToActiveTransition_returnsCurrentStatusAndActiveVariants() {
        ProductDetailView product = productWithStatus(ProductStatus.DRAFT);
        CategoryView category = new CategoryView(CATEGORY_ID, "Apparel", null, true, true, ListingRestriction.OPEN, true);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));
        when(categoryQueryPort.findViewByIds(List.of(CATEGORY_ID))).thenReturn(List.of(category));

        AssertProductUpdatableResult result = service.execute(
                new AssertProductUpdatableQuery(MERCHANT_ID, PRODUCT_ID, CATEGORY_ID, "ACTIVE", null)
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
                "ACTIVE",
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
    void execute_missingCategory_throwsCategoryNotFound() {
        ProductDetailView product = productWithStatus(ProductStatus.DRAFT);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));
        when(categoryQueryPort.findViewByIds(List.of(CATEGORY_ID))).thenReturn(List.of());

        AssertProductUpdatableQuery query = new AssertProductUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                CATEGORY_ID,
                "ACTIVE",
                null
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
        CategoryView prohibited = new CategoryView(CATEGORY_ID, "Restricted", null, true, false, ListingRestriction.RESTRICTED, true);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));
        when(categoryQueryPort.findViewByIds(List.of(CATEGORY_ID))).thenReturn(List.of(prohibited));

        AssertProductUpdatableQuery query = new AssertProductUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                CATEGORY_ID,
                "ACTIVE",
                null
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
        CategoryView category = new CategoryView(CATEGORY_ID, "Apparel", null, true, true, ListingRestriction.OPEN, true);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));
        when(categoryQueryPort.findViewByIds(List.of(CATEGORY_ID))).thenReturn(List.of(category));

        AssertProductUpdatableQuery query = new AssertProductUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                CATEGORY_ID,
                "DRAFT",
                null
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
        CategoryView category = new CategoryView(CATEGORY_ID, "Apparel", null, true, true, ListingRestriction.OPEN, true);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));
        when(categoryQueryPort.findViewByIds(List.of(CATEGORY_ID))).thenReturn(List.of(category));

        AssertProductUpdatableQuery query = new AssertProductUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                CATEGORY_ID,
                "UNKNOWN",
                null
        );

        assertThatThrownBy(() -> service.execute(query))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> {
                    CatalogServiceException catalogEx = (CatalogServiceException) ex;
                    assertThat(catalogEx.getMessageSource()).isInstanceOf(CatalogServiceError.InvalidEnumValue.class);
                });
    }

    @Test
    void execute_nonLeafCategory_throwsCategoryNotLeaf() {
        ProductDetailView product = productWithStatus(ProductStatus.DRAFT);
        CategoryView nonLeaf = new CategoryView(CATEGORY_ID, "Clothing", null, true, true, ListingRestriction.OPEN, false);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));
        when(categoryQueryPort.findViewByIds(List.of(CATEGORY_ID))).thenReturn(List.of(nonLeaf));

        AssertProductUpdatableQuery query = new AssertProductUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                CATEGORY_ID,
                "ACTIVE",
                null
        );

        assertThatThrownBy(() -> service.execute(query))
                .isInstanceOf(CatalogDomainValidationException.class)
                .satisfies(ex -> assertThat(((CatalogDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(CatalogDomainError.CategoryNotLeaf.class));
    }

    @Test
    void execute_restrictedCategoryWithoutCapability_throwsCategoryListingRestricted() {
        SellerListingCapabilityPort openOnlyPort = id -> Set.of(ListingCapability.OPEN_CATEGORY_LISTING);
        AssertProductUpdatableService restrictedService = new AssertProductUpdatableService(
                productQueryPort,
                categoryQueryPort,
                new CategoryEligibilityValidator(openOnlyPort)
        );
        ProductDetailView product = productWithStatus(ProductStatus.DRAFT);
        CategoryView restricted = new CategoryView(CATEGORY_ID, "Medical", null, true, true, ListingRestriction.RESTRICTED, true);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));
        when(categoryQueryPort.findViewByIds(List.of(CATEGORY_ID))).thenReturn(List.of(restricted));

        AssertProductUpdatableQuery query = new AssertProductUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                CATEGORY_ID,
                "ACTIVE",
                null
        );

        assertThatThrownBy(() -> restrictedService.execute(query))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> assertThat(((CatalogServiceException) ex).getMessageSource())
                        .isInstanceOf(CatalogServiceError.CategoryListingRestricted.class));
    }

    @Test
    void execute_staleProductVersion_throwsConcurrentModification() {
        ProductDetailView product = productWithStatus(ProductStatus.DRAFT);
        when(productQueryPort.findDetailByIdAndMerchantId(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));

        AssertProductUpdatableQuery query = new AssertProductUpdatableQuery(
                MERCHANT_ID,
                PRODUCT_ID,
                CATEGORY_ID,
                "ACTIVE",
                99L
        );

        assertThatThrownBy(() -> service.execute(query))
                .isInstanceOf(CatalogDomainValidationException.class)
                .satisfies(ex -> assertThat(((CatalogDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(CatalogDomainError.ConcurrentModification.class));
    }

    private static ProductDetailView productWithStatus(ProductStatus status) {
        return new ProductDetailView(
                PRODUCT_ID,
                "Classic Tee",
                MERCHANT_ID,
                status,
                "classic-tee",
                "NEW",
                null,
                CATEGORY_ID,
                false,
                0L,
                List.of(),
                List.of(),
                List.of(
                        new ProductDetailView.VariantView("var-1", "SKU-1", null, "ACTIVE", true, 0L, List.of(), null, List.of()),
                        new ProductDetailView.VariantView("var-2", "SKU-2", null, "ACTIVE", false, 0L, List.of(), null, List.of()),
                        new ProductDetailView.VariantView("var-del", "SKU-DEL", null, "DELETED", true, 0L, List.of(), null, List.of())
                )
        );
    }
}
