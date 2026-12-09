package com.catalog.application.command.handler;

import com.catalog.application.model.write.FinalizeRemovedVariantsCommand;
import com.catalog.application.service.FinalizeRemovedVariantsService;
import com.catalog.domain.aggregate.Product;
import com.catalog.domain.aggregate.ProductVariant;
import com.catalog.domain.event.ProductVariantDeletedEvent;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinalizeRemovedVariantsServiceTest {

    private static final Id MERCHANT_ID = new CommonId("merch-1");
    private static final Id PRODUCT_ID = new CommonId("prod-1");

    @Mock
    private ProductRepository productRepository;

    @Captor
    private ArgumentCaptor<Product> productCaptor;

    private FinalizeRemovedVariantsService service;

    @BeforeEach
    void setUp() {
        this.service = new FinalizeRemovedVariantsService(productRepository);
    }

    @Test
    void execute_removesSoftDeletedVariantsAndEmitsDeletedEvents() {
        Id keepId = new CommonId("var-keep");
        Id removedId = new CommonId("var-removed");
        Product product = Product.create(PRODUCT_ID, MERCHANT_ID, "Product", new CommonId("cat-1"));
        product.addVariant(ProductVariant.create(
                keepId,
                "SKU-KEEP",
                List.of(new ProductVariation(new CommonId("opt-1"), new CommonId("type-1")))
        ));
        product.addVariant(ProductVariant.create(
                removedId,
                "SKU-REM",
                List.of(new ProductVariation(new CommonId("opt-2"), new CommonId("type-1")))
        ));
        product.markVariantsDeletedSilently(List.of(removedId));
        product.pullEvents();

        when(productRepository.find(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));

        service.execute(new FinalizeRemovedVariantsCommand(
                MERCHANT_ID,
                PRODUCT_ID,
                List.of(removedId, new CommonId("already-gone"))
        ));

        verify(productRepository).save(productCaptor.capture());
        Product saved = productCaptor.getValue();
        assertThat(saved.findVariantById(removedId)).isEmpty();
        assertThat(saved.findVariantById(keepId)).isPresent();
        assertThat(saved.pullEvents())
                .singleElement()
                .satisfies(event -> {
                    ProductVariantDeletedEvent deletedEvent = (ProductVariantDeletedEvent) event;
                    assertThat(deletedEvent.variantId()).isEqualTo(removedId);
                });
    }

    @Test
    void execute_whenNoPendingVariantsPresent_isIdempotentNoOp() {
        Product product = Product.create(PRODUCT_ID, MERCHANT_ID, "Product", new CommonId("cat-1"));
        product.addVariant(ProductVariant.create(new CommonId("var-keep"), "SKU-KEEP", List.of()));
        when(productRepository.find(PRODUCT_ID, MERCHANT_ID)).thenReturn(Optional.of(product));

        service.execute(new FinalizeRemovedVariantsCommand(
                MERCHANT_ID,
                PRODUCT_ID,
                List.of(new CommonId("already-gone"))
        ));

        verify(productRepository, never()).save(any());
    }
}
