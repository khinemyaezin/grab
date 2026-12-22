package com.catalog.domain.valueobject;

import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConditionNoteTest {

    @Test
    void ofNullable_returnsNullForBlankOrWhitespace() {
        assertThat(ConditionNote.ofNullable(null)).isNull();
        assertThat(ConditionNote.ofNullable("")).isNull();
        assertThat(ConditionNote.ofNullable("   \t\n  ")).isNull();
    }

    @Test
    void ofNullable_trimsValidNoteAndAcceptsMaxLength() {
        String maxNote = "a".repeat(ConditionNote.MAX_LENGTH);
        assertThat(ConditionNote.ofNullable("  Light wear on box  ").value()).isEqualTo("Light wear on box");
        assertThat(ConditionNote.ofNullable(maxNote).value()).isEqualTo(maxNote);
    }

    @Test
    void ofNullable_rejectsNoteExceedingMaxLength() {
        String tooLong = "a".repeat(ConditionNote.MAX_LENGTH + 1);
        assertThatThrownBy(() -> ConditionNote.ofNullable(tooLong))
                .isInstanceOf(CatalogDomainValidationException.class)
                .satisfies(ex -> {
                    CatalogDomainValidationException validationEx = (CatalogDomainValidationException) ex;
                    assertThat(validationEx.getMessageSource()).isInstanceOf(CatalogDomainError.InvalidConditionNote.class);
                });
    }
}
