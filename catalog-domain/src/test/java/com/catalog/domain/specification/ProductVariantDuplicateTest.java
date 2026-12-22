package com.catalog.domain.specification;

import com.catalog.domain.aggregate.Product;
import com.catalog.domain.aggregate.ProductVariant;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.valueobject.ProductVariantStatus;
import com.catalog.domain.valueobject.ProductVariation;
import com.grab.framework.id.Id;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ProductVariantDuplicateTest {
    private Product product;

    static class CommonId implements Id {
        private final String id;

        public CommonId(String id) {
            this.id = id;
        }

        @Override
        public String getValue() {
            return this.id;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof CommonId commonId)) {
                return false;
            }
            return Objects.equals(id, commonId.id);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(id);
        }
    }

    @BeforeEach
    void setUp() {
        product = Product.create(new CommonId("product-1"), new CommonId("merchant-1"), "T-Shirt", new CommonId("clothing"));
    }

    @Test
    void shouldNotAddDuplicateVariantWithSameSKU() {
        ProductVariant variant1 = new ProductVariant(new CommonId("v1"), "SKU001", null, ProductVariantStatus.ACTIVE, List.of(
                new ProductVariation(new CommonId("red"), new CommonId("color")),
                new ProductVariation(new CommonId("small"), new CommonId("size"))
        ), true, List.of(), null, 0L);

        ProductVariant variant2 = new ProductVariant(new CommonId("v2"), "SKU001", null, ProductVariantStatus.ACTIVE, List.of(
                new ProductVariation(new CommonId("red"), new CommonId("color")),
                new ProductVariation(new CommonId("small"), new CommonId("size"))
        ), true, List.of(), null, 0L);

        assertDoesNotThrow(() -> product.addVariant(variant1));
        assertThrows(CatalogDomainValidationException.class, () -> product.addVariant(variant2));
        assertEquals(1, product.getVariants().size());
    }

    @Test
    void testAdded_sameVariations_returnFalse() {
        ProductVariant variant1 = new ProductVariant(new CommonId("v1"), "SKU001", null, ProductVariantStatus.ACTIVE, List.of(
                new ProductVariation(new CommonId("red"), new CommonId("color")),
                new ProductVariation(new CommonId("small"), new CommonId("size"))
        ), true, List.of(), null, 0L);

        ProductVariant variant2 = new ProductVariant(new CommonId("v2"), "SKU002", null, ProductVariantStatus.ACTIVE, List.of(
                new ProductVariation(new CommonId("red"), new CommonId("color")),
                new ProductVariation(new CommonId("small"), new CommonId("size"))
        ), true, List.of(), null, 0L);

        assertDoesNotThrow(() -> product.addVariant(variant1));
        assertThrows(CatalogDomainValidationException.class, () -> product.addVariant(variant2));
    }

    @Test
    void shouldNotAddDuplicateVariantWithSameVariationsInDifferentOrder() {
        ProductVariant variant1 = new ProductVariant(new CommonId("v1"), "SKU001", null, ProductVariantStatus.ACTIVE, List.of(
                new ProductVariation(new CommonId("red"), new CommonId("color")),
                new ProductVariation(new CommonId("small"), new CommonId("size"))
        ), true, List.of(), null, 0L);

        ProductVariant variant2 = new ProductVariant(new CommonId("v2"), "SKU002", null, ProductVariantStatus.ACTIVE, List.of(
                new ProductVariation(new CommonId("small"), new CommonId("size")),
                new ProductVariation(new CommonId("red"), new CommonId("color"))
        ), true, List.of(), null, 0L);

        assertDoesNotThrow(() -> product.addVariant(variant1));
        assertThrows(CatalogDomainValidationException.class, () -> product.addVariant(variant2));
        assertEquals(1, product.getVariants().size());
    }

    @Test
    void shouldNotAddDuplicateVariantWithSameSku() {
        ProductVariant variant1 = new ProductVariant(new CommonId("v1"), "SKU001", null, ProductVariantStatus.ACTIVE, List.of(
                new ProductVariation(new CommonId("red"), new CommonId("color")),
                new ProductVariation(new CommonId("small"), new CommonId("size"))
        ), true, List.of(), null, 0L);

        ProductVariant variant2 = new ProductVariant(new CommonId("v2"), "SKU001", null, ProductVariantStatus.ACTIVE, List.of(
                new ProductVariation(new CommonId("small"), new CommonId("size")),
                new ProductVariation(new CommonId("red"), new CommonId("color"))
        ), true, List.of(), null, 0L);

        assertDoesNotThrow(() -> product.addVariant(variant1));
        assertThrows(CatalogDomainValidationException.class, () -> product.addVariant(variant2));
        assertEquals(1, product.getVariants().size());
    }

    @Test
    void shouldAddVariantWithDifferentVariations() {
        ProductVariant variant1 = new ProductVariant(new CommonId("v1"), "SKU001", null, ProductVariantStatus.ACTIVE, List.of(
                new ProductVariation(new CommonId("red"), new CommonId("color")),
                new ProductVariation(new CommonId("small"), new CommonId("size"))
        ), true, List.of(), null, 0L);

        ProductVariant variant2 = new ProductVariant(new CommonId("v2"), "SKU002", null, ProductVariantStatus.ACTIVE, List.of(
                new ProductVariation(new CommonId("blue"), new CommonId("color")),
                new ProductVariation(new CommonId("small"), new CommonId("size"))
        ), true, List.of(), null, 0L);
        assertDoesNotThrow(() -> product.addVariant(variant1));
        assertDoesNotThrow(() -> product.addVariant(variant2));
        assertEquals(2, product.getVariants().size());
    }
}
