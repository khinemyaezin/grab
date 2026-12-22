package com.catalog.application.command.handler;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.write.RestoreVariantCommand;
import com.catalog.application.service.RestoreVariantService;
import com.catalog.domain.aggregate.Product;
import com.catalog.domain.aggregate.ProductVariant;
import com.catalog.domain.port.outbound.ProductRepository;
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
class RestoreVariantServiceTest {

    private static final Id MERCHANT_ID = new CommonId("merch-1");
    private static final Id PRODUCT_ID = new CommonId("prod-1");
    private static final Id VARIANT_ID = new CommonId("var-1");

    @Mock
    private ProductRepository productRepository;

    @Captor
    private ArgumentCaptor<Product> productCaptor;

    private RestoreVariantService service;

    @BeforeEach
    void setUp() {
        this.service = new RestoreVariantService(productRepository);
    }

    @Test
    void execute_restoresPreviousSkuAndManageInventory() {
        Product product = productWithVariant("NEW-SKU", true);
        when(productRepository.find(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));
        when(productRepository.isSkuTaken(MERCHANT_ID, "OLD-SKU", VARIANT_ID.getValue())).thenReturn(false);

        RestoreVariantCommand command = new RestoreVariantCommand(
                MERCHANT_ID,
                PRODUCT_ID,
                VARIANT_ID,
                "NEW-SKU",
                "OLD-SKU",
                null,
                false
        );
        service.execute(command);

        verify(productRepository).save(productCaptor.capture());
        Product saved = productCaptor.getValue();
        assertThat(saved.findVariantById(VARIANT_ID))
                .isPresent()
                .hasValueSatisfying(variant -> {
                    assertThat(variant.getSku()).isEqualTo("OLD-SKU");
                    assertThat(variant.isManageInventory()).isFalse();
                });
    }

    @Test
    void execute_alreadyRestored_isIdempotentNoOp() {
        Product product = productWithVariant("OLD-SKU", false);
        when(productRepository.find(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));

        RestoreVariantCommand command = new RestoreVariantCommand(
                MERCHANT_ID,
                PRODUCT_ID,
                VARIANT_ID,
                "NEW-SKU",
                "OLD-SKU",
                null,
                false
        );
        service.execute(command);

        verify(productRepository, never()).save(any());
    }

    @Test
    void execute_concurrentSkuModification_throwsVariantUpdateFailed() {
        Product product = productWithVariant("CONCURRENT-SKU", true);
        when(productRepository.find(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));

        RestoreVariantCommand command = new RestoreVariantCommand(
                MERCHANT_ID,
                PRODUCT_ID,
                VARIANT_ID,
                "NEW-SKU",
                "OLD-SKU",
                null,
                false
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> {
                    CatalogServiceException catalogEx = (CatalogServiceException) ex;
                    assertThat(catalogEx.getMessageSource()).isInstanceOf(CatalogServiceError.VariantUpdateFailed.class);
                });
        verify(productRepository, never()).save(any());
    }

    private static Product productWithVariant(String sku, boolean manageInventory) {
        Product product = Product.create(PRODUCT_ID, MERCHANT_ID, "Product", new CommonId("cat-1"));
        ProductVariation variation = new ProductVariation(new CommonId("opt-1"), new CommonId("type-1"));
        ProductVariant variant = ProductVariant.create(VARIANT_ID, sku, List.of(variation), manageInventory);
        product.addVariant(variant);
        return product;
    }
}
