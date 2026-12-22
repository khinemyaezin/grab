package com.catalog.domain.aggregate;

import com.catalog.domain.event.CategoryChangedEvent;
import com.catalog.domain.event.ProductMediaChangedEvent;
import com.catalog.domain.event.ProductStatusChangedEvent;
import com.catalog.domain.event.ProductUpdatedEvent;
import com.catalog.domain.event.ProductVariantChangeEvent;
import com.catalog.domain.event.ProductVariantDeletedEvent;
import com.catalog.domain.event.ProductVariantRestoredEvent;
import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.valueobject.ListingCondition;
import com.catalog.domain.valueobject.ProductMetadata;
import com.catalog.domain.valueobject.ProductStatus;
import com.catalog.domain.valueobject.ProductVariantStatus;
import com.catalog.domain.valueobject.ProductVariation;
import com.grab.framework.domain.Event;
import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductSnapshotRestoreTest {

    @Test
    void restoreSnapshot_restoresAllFieldsIncludingActiveToDraftAndSoftDeletedVariants() {
        Id productId = new CommonId("prod-1");
        Id merchantId = new CommonId("merch-1");
        Id oldCategoryId = new CommonId("cat-old");
        Id newCategoryId = new CommonId("cat-new");
        Id oldVariantId = new CommonId("var-1");
        Id droppedVariantId = new CommonId("var-2");

        Description oldDesc = Description.create(new CommonId("d-1"), "overview", "Overview", "Old body");
        ProductMedia oldMedia = new ProductMedia(new CommonId("m-1"), "k-old", "https://cdn/old.jpg", "image/jpeg", 0);
        List<ProductVariation> vars1 = List.of(new ProductVariation(new CommonId("opt-1"), new CommonId("type-1")));
        List<ProductVariation> vars2 = List.of(new ProductVariation(new CommonId("opt-2"), new CommonId("type-1")));

        ProductVariant initialVar1 = new ProductVariant(
                oldVariantId,
                "SKU-1-OLD",
                "012345678905",
                ProductVariantStatus.ACTIVE,
                vars1,
                false,
                Set.of(new CommonId("m-1")),
                new CommonId("m-1"),
                0L
        );
        ProductVariant initialVar2 = ProductVariant.create(droppedVariantId, "SKU-2", vars2, true);

        Product product = new Product(
                productId,
                merchantId,
                "Old Product",
                oldCategoryId,
                ListingCondition.NEW,
                null,
                ProductStatus.DRAFT,
                "old-product",
                List.of(oldDesc),
                List.of(oldMedia),
                List.of(initialVar1, initialVar2),
                0L
        );

        ProductMetadata beforeMetadata = product.metadata();
        ProductStatus beforeStatus = product.getStatus();
        List<Description> beforeDescriptions = List.copyOf(product.getDescriptions());
        List<ProductMedia> beforeMedias = List.copyOf(product.getMedias());
        ProductVariant snapshotVar1 = new ProductVariant(
                oldVariantId,
                "SKU-1-OLD",
                "012345678905",
                ProductVariantStatus.ACTIVE,
                vars1,
                false,
                Set.of(new CommonId("m-1")),
                new CommonId("m-1"),
                0L
        );
        ProductVariant snapshotVar2 = ProductVariant.create(droppedVariantId, "SKU-2", vars2, true);
        List<ProductVariant> beforeVariants = List.of(snapshotVar1, snapshotVar2);

        product.updateMetadata(new ProductMetadata("New Product", newCategoryId, ListingCondition.USED, "Minor wear on box", "new-product"));
        ProductVariant updatedVar1 = ProductVariant.create(oldVariantId, "SKU-1-NEW", vars1, true);
        product.updateVariant(initialVar1, updatedVar1);
        product.markVariantsDeletedSilently(List.of(droppedVariantId));
        product.replaceDescriptions(List.of(Description.create(new CommonId("d-2"), "specs", "Specs", "New")));
        product.replaceMedias(List.of(new ProductMedia(new CommonId("m-2"), "k-new", "https://cdn/new.jpg", "image/jpeg", 0)));
        product.changeStatus(ProductStatus.ACTIVE);
        product.pullEvents();

        product.restoreSnapshot(beforeMetadata, beforeStatus, beforeDescriptions, beforeMedias, beforeVariants);

        assertThat(product.getName()).isEqualTo("Old Product");
        assertThat(product.getCategoryId()).isEqualTo(oldCategoryId);
        assertThat(product.getListingCondition()).isEqualTo(ListingCondition.NEW);
        assertThat(product.getConditionNote()).isNull();
        assertThat(product.getSlug()).isEqualTo("old-product");
        assertThat(product.getStatus()).isEqualTo(ProductStatus.DRAFT);
        assertThat(product.getDescriptions()).containsExactly(oldDesc);
        assertThat(product.getMedias()).containsExactly(oldMedia);
        assertThat(product.getActiveVariants()).hasSize(2);
        assertThat(product.findVariantById(oldVariantId))
                .isPresent()
                .hasValueSatisfying(v -> {
                    assertThat(v.getSku()).isEqualTo("SKU-1-OLD");
                    assertThat(v.getBarcode()).isEqualTo("012345678905");
                    assertThat(v.isManageInventory()).isFalse();
                });
        assertThat(product.findVariantById(droppedVariantId))
                .isPresent()
                .hasValueSatisfying(v -> assertThat(v.isActive()).isTrue());

        List<Event> events = product.pullEvents();
        assertThat(events).anyMatch(CategoryChangedEvent.class::isInstance);
        assertThat(events).anyMatch(ProductUpdatedEvent.class::isInstance);
        assertThat(events).anyMatch(ProductMediaChangedEvent.class::isInstance);
        assertThat(events).anyMatch(event ->
                event instanceof ProductStatusChangedEvent statusEvent
                        && "ACTIVE".equals(statusEvent.oldStatus())
                        && "DRAFT".equals(statusEvent.newStatus())
        );
        assertThat(events).anyMatch(event ->
                event instanceof ProductVariantRestoredEvent restoredEvent
                        && droppedVariantId.equals(restoredEvent.variantId())
        );
        assertThat(events).anyMatch(event ->
                event instanceof ProductVariantChangeEvent changeEvent
                        && oldVariantId.equals(changeEvent.variantId())
                        && "SKU-1-OLD".equals(changeEvent.sku())
        );
    }

    @Test
    void markVariantsDeletedSilently_defersDeletedEventAndProtectsLastActiveVariant() {
        Id productId = new CommonId("prod-1");
        Id v1 = new CommonId("var-1");
        Id v2 = new CommonId("var-2");

        Product product = Product.create(productId, new CommonId("merch-1"), "Item", new CommonId("cat-1"));
        product.addVariant(ProductVariant.create(
                v1,
                "SKU-1",
                List.of(new ProductVariation(new CommonId("opt-1"), new CommonId("type-1")))
        ));
        product.addVariant(ProductVariant.create(
                v2,
                "SKU-2",
                List.of(new ProductVariation(new CommonId("opt-2"), new CommonId("type-1")))
        ));
        product.pullEvents();

        List<Id> marked = product.markVariantsDeletedSilently(List.of(v2));

        assertThat(marked).containsExactly(v2);
        assertThat(product.findVariantById(v2))
                .isPresent()
                .hasValueSatisfying(variant -> assertThat(variant.isDeleted()).isTrue());
        assertThat(product.pullEvents()).noneMatch(ProductVariantDeletedEvent.class::isInstance);

        assertThatThrownBy(() -> product.markVariantsDeletedSilently(List.of(v1)))
                .isInstanceOf(CatalogDomainValidationException.class)
                .satisfies(ex -> {
                    CatalogDomainValidationException validationEx = (CatalogDomainValidationException) ex;
                    assertThat(validationEx.getMessageSource())
                            .isInstanceOf(CatalogDomainError.CannotDeleteLastActiveVariant.class);
                });
    }
}
