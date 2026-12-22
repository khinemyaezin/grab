package com.catalog.application.command.handler;

import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.write.ModerateProductCommand;
import com.catalog.application.model.write.ModerateProductResult;
import com.catalog.application.service.CategoryEligibilityValidator;
import com.catalog.application.service.ModerateProductService;
import com.catalog.domain.aggregate.Category;
import com.catalog.domain.aggregate.Description;
import com.catalog.domain.aggregate.Product;
import com.catalog.domain.aggregate.ProductMedia;
import com.catalog.domain.aggregate.ProductVariant;
import com.catalog.domain.port.outbound.CategoryRepository;
import com.catalog.domain.port.outbound.ProductRepository;
import com.catalog.domain.valueobject.ListingCapability;
import com.catalog.domain.valueobject.ListingCondition;
import com.catalog.domain.valueobject.ProductStatus;
import com.catalog.domain.valueobject.ProductVariation;

import java.util.EnumSet;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ModerateProductServiceTest {

    private static final String MERCHANT_ID = "merchant-1";

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;

    @Captor
    private ArgumentCaptor<Product> productCaptor;

    private ModerateProductService service;

    @BeforeEach
    void setUp() {
        service = new ModerateProductService(
                productRepository,
                categoryRepository,
                new CategoryEligibilityValidator(id -> EnumSet.allOf(ListingCapability.class))
        );
    }

    @Test
    void handle_publishMovesProductActive() {
        Id merchantId = id(MERCHANT_ID);
        Product product = draftProduct(merchantId, id("product-2"), id("category-1"));
        product.addVariant(ProductVariant.create(
                id("variant-" + product.getId().getValue()),
                "SKU-" + product.getId().getValue(),
                List.of(new ProductVariation(id("opt-red"), id("type-color")))
        ));
        Category category = Category.createRoot(id("category-1"), "Category");

        when(productRepository.find(product.getId(), merchantId)).thenReturn(Optional.of(product));
        when(categoryRepository.find(product.getCategoryId())).thenReturn(Optional.of(category));

        ModerateProductResult result = service.execute(
                new ModerateProductCommand(merchantId, product.getId(), "PUBLISH", null, null)
        );

        verify(productRepository).save(productCaptor.capture());
        assertThat(productCaptor.getValue().getStatus()).isEqualTo(ProductStatus.ACTIVE);
        assertThat(result.action()).isEqualTo("PUBLISH");
        assertThat(result.oldStatus()).isEqualTo(ProductStatus.DRAFT.name());
        assertThat(result.newStatus()).isEqualTo(ProductStatus.ACTIVE.name());
    }

    @Test
    void handle_suspendPublishAndRestoreToDraftOrActiveRoundTripsLifecycle() {
        Id merchantId = id(MERCHANT_ID);
        Product product = activeProduct(merchantId, id("product-4"), id("category-1"));
        Category category = Category.createRoot(id("category-1"), "Category");

        when(productRepository.find(product.getId(), merchantId)).thenReturn(Optional.of(product));
        when(categoryRepository.find(product.getCategoryId())).thenReturn(Optional.of(category));

        ModerateProductResult suspendResult = service.execute(
                new ModerateProductCommand(merchantId, product.getId(), "SUSPEND", "Policy violation", null)
        );
        assertThat(suspendResult.newStatus()).isEqualTo(ProductStatus.SUSPENDED.name());

        ModerateProductResult republishResult = service.execute(
                new ModerateProductCommand(merchantId, product.getId(), "PUBLISH", null, null)
        );
        assertThat(republishResult.oldStatus()).isEqualTo(ProductStatus.SUSPENDED.name());
        assertThat(republishResult.newStatus()).isEqualTo(ProductStatus.ACTIVE.name());

        product.delete();

        ModerateProductResult restoreActiveResult = service.execute(
                new ModerateProductCommand(merchantId, product.getId(), "RESTORE", null, "ACTIVE")
        );
        assertThat(restoreActiveResult.oldStatus()).isEqualTo(ProductStatus.ARCHIVED.name());
        assertThat(restoreActiveResult.newStatus()).isEqualTo(ProductStatus.ACTIVE.name());
    }

    @Test
    void handle_crossTenantOrMissingProductThrowsNotFound() {
        Id merchantId = id("other-merchant");
        Id productId = id("missing-product");
        when(productRepository.find(productId, merchantId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(
                new ModerateProductCommand(merchantId, productId, "PUBLISH", null, null)
        ))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(exception -> assertThat(((CatalogServiceException) exception).getMessageSource().code())
                        .isEqualTo("cat.service.product.not_found"));
    }

    private Product draftProduct(Id merchantId, Id productId, Id categoryId) {
        return Product.create(
                productId,
                merchantId,
                "Product",
                categoryId,
                ListingCondition.USED,
                "Lightly used with minor scuffing on back.",
                "product",
                List.of(new Description(null, "default", "Product", "Description")),
                List.of(new ProductMedia(null, "/images/product.jpg", "/images/product.jpg", "image/png", 0))
        );
    }

    private Product activeProduct(Id merchantId, Id productId, Id categoryId) {
        Product product = draftProduct(merchantId, productId, categoryId);
        product.addVariant(ProductVariant.create(
                id("variant-" + productId.getValue()),
                "SKU-" + productId.getValue(),
                List.of(new ProductVariation(id("opt-red"), id("type-color")))
        ));
        product.publish();
        product.pullEvents();
        return product;
    }

    private Id id(String value) {
        return new CommonId(value);
    }
}
