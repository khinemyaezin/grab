package com.catalog.domain.valueobject;

import com.catalog.domain.exception.CatalogDomainValidationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogValueObjectsTest {

    @Test
    void sku_trimsAndComparesCaseInsensitively() {
        Sku first = Sku.of("  SKU-Alpha-1  ");
        Sku second = Sku.of("sku-alpha-1");

        assertThat(first.value()).isEqualTo("SKU-Alpha-1");
        assertThat(first.normalized()).isEqualTo("sku-alpha-1");
        assertThat(first.sameAs(second)).isTrue();
    }

    @Test
    void sku_rejectsBlankAndOverlong() {
        assertThatThrownBy(() -> Sku.of("   "))
                .isInstanceOf(CatalogDomainValidationException.class);
        assertThatThrownBy(() -> Sku.of("A".repeat(Sku.MAX_LENGTH + 1)))
                .isInstanceOf(CatalogDomainValidationException.class);
    }

    @Test
    void productTitle_trimsAndRejectsBlank() {
        ProductTitle title = ProductTitle.of("  Essential Hoodie  ");
        assertThat(title.value()).isEqualTo("Essential Hoodie");
        assertThatThrownBy(() -> ProductTitle.of("   "))
                .isInstanceOf(CatalogDomainValidationException.class);
    }

    @Test
    void productSlug_sanitizesRawAndValidatesUrlSafety() {
        ProductSlug slug = ProductSlug.fromRaw("  Men's T-Shirt & Hoodie (2026)!  ");
        assertThat(slug.value()).isEqualTo("men-s-t-shirt-hoodie-2026");

        assertThatThrownBy(() -> ProductSlug.of("Invalid Slug!"))
                .isInstanceOf(CatalogDomainValidationException.class);
    }

    @Test
    void productStatus_enforcesValidTransitions() {
        assertThat(ProductStatus.DRAFT.canTransitionTo(ProductStatus.ACTIVE)).isTrue();
        assertThat(ProductStatus.ACTIVE.canTransitionTo(ProductStatus.SUSPENDED)).isTrue();
        assertThat(ProductStatus.SUSPENDED.canTransitionTo(ProductStatus.ACTIVE)).isTrue();
        assertThat(ProductStatus.ARCHIVED.canTransitionTo(ProductStatus.DRAFT)).isTrue();
        assertThat(ProductStatus.ARCHIVED.canTransitionTo(ProductStatus.ACTIVE)).isTrue();
        assertThat(ProductStatus.ARCHIVED.canTransitionTo(ProductStatus.SUSPENDED)).isFalse();
    }
}

