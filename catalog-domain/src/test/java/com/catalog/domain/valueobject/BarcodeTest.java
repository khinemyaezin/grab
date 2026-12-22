package com.catalog.domain.valueobject;

import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BarcodeTest {

    @Test
    void ofNullable_normalizesBlankAndWhitespaceToNull() {
        assertThat(Barcode.ofNullable(null)).isNull();
        assertThat(Barcode.ofNullable("")).isNull();
        assertThat(Barcode.ofNullable("   ")).isNull();
    }

    @Test
    void ofNullable_acceptsStandardBarcodeFormats() {
        assertThat(Barcode.ofNullable(" 12345678 ").value()).isEqualTo("12345678");
        assertThat(Barcode.ofNullable("012345678905").value()).isEqualTo("012345678905");
        assertThat(Barcode.ofNullable("4006381333931").value()).isEqualTo("4006381333931");
        assertThat(Barcode.ofNullable("00012345678905").value()).isEqualTo("00012345678905");
        assertThat(Barcode.ofNullable("080442957x").value()).isEqualTo("080442957X");
    }

    @Test
    void ofNullable_rejectsInvalidFormat() {
        assertThatThrownBy(() -> Barcode.ofNullable("abc-123"))
                .isInstanceOf(CatalogDomainValidationException.class)
                .satisfies(ex -> {
                    CatalogDomainValidationException validationEx = (CatalogDomainValidationException) ex;
                    assertThat(validationEx.getMessageSource()).isInstanceOf(CatalogDomainError.InvalidBarcode.class);
                });
        assertThatThrownBy(() -> Barcode.ofNullable("12345"))
                .isInstanceOf(CatalogDomainValidationException.class);
        assertThatThrownBy(() -> Barcode.ofNullable("123456789012345"))
                .isInstanceOf(CatalogDomainValidationException.class);
    }
}
