package com.catalog.domain.policy;

import com.catalog.domain.aggregate.Product;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.valueobject.ProductStatus;
import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductPublicationPolicyTest {

    private final ProductPublicationPolicy policy = new ProductPublicationPolicy();

    @Test
    void isPublishable_isTrueForActiveProduct() {
        assertThat(policy.isPublishable(product(ProductStatus.ACTIVE))).isTrue();
    }

    @Test
    void isPublishable_isFalseForNonActiveProduct() {
        assertThat(policy.isPublishable(product(ProductStatus.DRAFT))).isFalse();
    }

    @Test
    void requirePublishable_allowsActiveProduct() {
        assertThatCode(() -> policy.requirePublishable(product(ProductStatus.ACTIVE)))
                .doesNotThrowAnyException();
    }

    @Test
    void requirePublishable_rejectsNonActiveProduct() {
        assertThatThrownBy(() -> policy.requirePublishable(product(ProductStatus.DRAFT)))
                .isInstanceOf(CatalogDomainValidationException.class)
                .hasMessageContaining("ACTIVE");
    }

    private static Product product(ProductStatus status) {
        return new Product(
                id("product-1"),
                id("merchant-1"),
                "Shirt",
                id("cat-1"),
                null,
                null,
                status,
                null,
                null,
                null,
                List.of(),
                0L
        );
    }

    private static Id id(String value) {
        return new CommonId(value);
    }
}
