package com.catalog.domain.policy;

import com.catalog.domain.aggregate.Category;
import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.valueobject.ConditionNote;
import com.catalog.domain.valueobject.ListingCapability;
import com.catalog.domain.valueobject.ListingCondition;
import com.catalog.domain.valueobject.ListingRestriction;
import com.grab.framework.id.impl.CommonId;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ListingAndCategoryPolicyTest {

    @Test
    void listingConditionPolicy_allowsNewWithoutNoteAndRequiresNoteForUsedAndRefurbished() {
        assertThatCode(() -> ListingConditionPolicy.validate(ListingCondition.NEW, null))
                .doesNotThrowAnyException();
        assertThatCode(() -> ListingConditionPolicy.validate(ListingCondition.NEW, ConditionNote.ofNullable("Factory sealed")))
                .doesNotThrowAnyException();
        assertThatCode(() -> ListingConditionPolicy.validate(ListingCondition.USED, ConditionNote.ofNullable("Minor scuff")))
                .doesNotThrowAnyException();
        assertThatCode(() -> ListingConditionPolicy.validate(ListingCondition.REFURBISHED, ConditionNote.ofNullable("New battery")))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> ListingConditionPolicy.validate(ListingCondition.USED, null))
                .isInstanceOf(CatalogDomainValidationException.class)
                .satisfies(ex -> {
                    CatalogDomainValidationException validationEx = (CatalogDomainValidationException) ex;
                    assertThat(validationEx.getMessageSource()).isInstanceOf(CatalogDomainError.ConditionNoteRequired.class);
                });
        assertThatThrownBy(() -> ListingConditionPolicy.validate(ListingCondition.REFURBISHED, null))
                .isInstanceOf(CatalogDomainValidationException.class);
    }

    @Test
    void categoryEligibilityPolicy_rejectsRestrictedCategoryWithoutRestrictedCapability() {
        Category restricted = new Category(
                new CommonId("cat-1"),
                "Medical Supplies",
                null,
                true,
                true,
                ListingRestriction.RESTRICTED,
                true
        );
        Category open = new Category(
                new CommonId("cat-2"),
                "Books",
                null,
                true,
                true,
                ListingRestriction.OPEN,
                true
        );

        assertThatCode(() -> CategoryEligibilityPolicy.validate(open, Set.of(ListingCapability.OPEN_CATEGORY_LISTING)))
                .doesNotThrowAnyException();
        assertThatCode(() -> CategoryEligibilityPolicy.validate(
                restricted,
                Set.of(ListingCapability.OPEN_CATEGORY_LISTING, ListingCapability.RESTRICTED_CATEGORY_LISTING)
        )).doesNotThrowAnyException();
        assertThatThrownBy(() -> CategoryEligibilityPolicy.validate(restricted, Set.of(ListingCapability.OPEN_CATEGORY_LISTING)))
                .isInstanceOf(CatalogDomainValidationException.class)
                .satisfies(ex -> {
                    CatalogDomainValidationException validationEx = (CatalogDomainValidationException) ex;
                    assertThat(validationEx.getMessageSource()).isInstanceOf(CatalogDomainError.CategoryListingRestricted.class);
                });
    }
}
