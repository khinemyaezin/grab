package com.catalog.application.command.handler;

import com.catalog.application.service.UpdateProductService;

import com.catalog.domain.service.MatrixCombinationService;

import com.catalog.domain.aggregate.Category;
import com.catalog.domain.aggregate.Description;
import com.catalog.domain.aggregate.Product;
import com.catalog.domain.aggregate.ProductMedia;
import com.catalog.domain.aggregate.ProductVariant;
import com.catalog.domain.port.outbound.CategoryRepository;
import com.catalog.domain.port.outbound.ProductRepository;
import com.catalog.domain.service.MatrixCombinationSynchronizer;
import com.catalog.domain.service.MatrixKeyGenerator;
import com.catalog.domain.service.SkuGenerator;
import com.catalog.domain.valueobject.ListingCapability;
import com.catalog.domain.valueobject.ProductStatus;
import com.catalog.domain.valueobject.ProductVariantStatus;
import com.catalog.domain.valueobject.ProductVariation;
import com.catalog.domain.event.ProductVariantDeletedEvent;
import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.catalog.application.model.write.UpdateProductCommand;
import com.catalog.application.model.write.UpdateProductResult;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.service.CategoryEligibilityValidator;
import com.catalog.application.service.StandaloneVariationFactory;
import com.catalog.application.service.UniqueSlugResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateProductServiceTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private UniqueSlugResolver uniqueSlugResolver;
    @Mock
    private IdGenerator idGenerator;
    @Mock
    private SkuGenerator skuGenerator;
    @Mock
    private MatrixCombinationService matrixCombinationService;
    @Mock
    private MatrixCombinationSynchronizer matrixCombinationSynchronizer;
    @Mock
    private MatrixKeyGenerator matrixKeyGenerator;

    @Captor
    private ArgumentCaptor<Product> productCaptor;

    private UpdateProductService service;

    private static final String PRODUCT_ID = "product-123";
    private static final String CATEGORY_ID = "category-456";
    private static final String NEW_CATEGORY_ID = "category-789";
    private static final String VARIANT_ID = "variant-abc";
    private static final String STANDALONE_SKU = "SKU-STANDALONE";
    private static final String UPDATED_SKU = "SKU-UPDATED";

    @BeforeEach
    void setUp() {
        service = new UpdateProductService(
                productRepository,
                categoryRepository,
                uniqueSlugResolver,
                idGenerator,
                skuGenerator,
                matrixCombinationService,
                matrixCombinationSynchronizer,
                matrixKeyGenerator,
                new CategoryEligibilityValidator(id -> EnumSet.allOf(ListingCapability.class))
        );
    }

    @Test
    void handle_updatesNameAndCategory() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id newCategoryId = new CommonId(NEW_CATEGORY_ID);

        Product existing = Product.create(productId, productId, "Old Name", categoryId);
        when(productRepository.find(productId, productId)).thenReturn(Optional.of(existing));
        when(categoryRepository.find(newCategoryId)).thenReturn(Optional.of(Category.createRoot(newCategoryId, "Category")));

        UpdateProductCommand command = new UpdateProductCommand(
                productId,
                productId,
                "New Name",
                newCategoryId,
                null,
                null,
                null,
                null,
                null,
                false,
                null
        );
        UpdateProductResult result = service.execute(command);

        verify(productRepository).save(productCaptor.capture());
        Product saved = productCaptor.getValue();

        assertThat(saved.getName()).isEqualTo("New Name");
        assertThat(saved.getCategoryId()).isEqualTo(newCategoryId);
        assertThat(saved.getSlug()).isEqualTo("old-name");

        assertThat(result.productId()).isEqualTo(PRODUCT_ID);
        assertThat(result.name()).isEqualTo("New Name");
        assertThat(result.categoryId()).isEqualTo(NEW_CATEGORY_ID);
        assertThat(result.status()).isEqualTo(ProductStatus.DRAFT.name());
        assertThat(result.slug()).isEqualTo("old-name");
        assertThat(result.beforeSnapshot()).isNotNull();
        assertThat(result.beforeSnapshot().name()).isEqualTo("Old Name");
        assertThat(result.beforeSnapshot().categoryId()).isEqualTo(CATEGORY_ID);
    }

    @Test
    void handle_whenStatusActive_leavesDraftUntilApplyStatus() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id variantId = new CommonId(VARIANT_ID);
        Product existing = publishableProduct(productId, categoryId, variantId);
        stubProductAndCategory(productId, categoryId, existing);

        UpdateProductCommand command = new UpdateProductCommand(
                productId,
                productId,
                "Old Name",
                categoryId,
                null,
                null,
                null,
                null,
                "ACTIVE",
                false,
                null
        );
        UpdateProductResult result = service.execute(command);

        verify(productRepository).save(productCaptor.capture());
        assertThat(productCaptor.getValue().getStatus()).isEqualTo(ProductStatus.DRAFT);
        assertThat(result.status()).isEqualTo(ProductStatus.DRAFT.name());
    }

    @Test
    void handle_whenStatusOmitted_leavesDraft() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id variantId = new CommonId(VARIANT_ID);
        Product existing = publishableProduct(productId, categoryId, variantId);
        stubProductAndCategory(productId, categoryId, existing);

        UpdateProductCommand command = new UpdateProductCommand(
                productId,
                productId,
                "Old Name",
                categoryId,
                null,
                null,
                null,
                null,
                null,
                false,
                null
        );
        UpdateProductResult result = service.execute(command);

        verify(productRepository).save(productCaptor.capture());
        assertThat(productCaptor.getValue().getStatus()).isEqualTo(ProductStatus.DRAFT);
        assertThat(result.status()).isEqualTo(ProductStatus.DRAFT.name());
    }

    @Test
    void handle_productNotFoundThrows() {
        Id productId = new CommonId(PRODUCT_ID);
        when(productRepository.find(productId, productId)).thenReturn(Optional.empty());

        UpdateProductCommand command = new UpdateProductCommand(
                productId,
                productId,
                "Name",
                new CommonId(CATEGORY_ID),
                null,
                null,
                null,
                null,
                null,
                false,
                null
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(exception -> {
                    CatalogServiceException typed = (CatalogServiceException) exception;
                    assertThat(typed.getMessageSource().code()).isEqualTo("cat.service.product.not_found");
                    assertThat(typed.getMessageSource().kind()).isEqualTo(ErrorCategory.NOT_FOUND);
                });
    }

    @Test
    void handle_categoryNotFoundThrows() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id missingCategoryId = new CommonId(NEW_CATEGORY_ID);
        Product existing = Product.create(productId, productId, "Old Name", categoryId);

        when(productRepository.find(productId, productId)).thenReturn(Optional.of(existing));
        when(categoryRepository.find(missingCategoryId)).thenReturn(Optional.empty());

        UpdateProductCommand command = new UpdateProductCommand(
                productId,
                productId,
                "New Name",
                missingCategoryId,
                null,
                null,
                null,
                null,
                null,
                false,
                null
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(exception -> {
                    CatalogServiceException typed = (CatalogServiceException) exception;
                    assertThat(typed.getMessageSource().code()).isEqualTo("cat.service.category.not_found");
                    assertThat(typed.getMessageSource().kind()).isEqualTo(ErrorCategory.NOT_FOUND);
                });
    }

    @Test
    void handle_fullSyncStandaloneSameSku_keepsVariantIdAndSkipsMatrix() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id variantId = new CommonId(VARIANT_ID);
        Product existing = productWithStandalone(productId, categoryId, variantId, STANDALONE_SKU);

        stubProductAndCategory(productId, categoryId, existing);

        UpdateProductResult result = service.execute(standaloneFullSyncCommand(
                productId,
                categoryId,
                STANDALONE_SKU,
                List.of(),
                List.of()
        ));

        verify(productRepository).save(productCaptor.capture());
        Product saved = productCaptor.getValue();
        ProductVariant savedVariant = saved.getVariants().getFirst();

        assertThat(savedVariant.getId()).isEqualTo(variantId);
        assertThat(savedVariant.getSku()).isEqualTo(STANDALONE_SKU);
        assertThat(result.variants()).containsExactly(new UpdateProductResult.VariantRef(VARIANT_ID, STANDALONE_SKU));
        verifyNoInteractions(matrixCombinationService, matrixCombinationSynchronizer, matrixKeyGenerator);
    }

    @Test
    void handle_fullSyncStandaloneNewSku_updatesSkuAndKeepsVariantId() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id variantId = new CommonId(VARIANT_ID);
        Product existing = productWithStandalone(productId, categoryId, variantId, STANDALONE_SKU);

        stubProductAndCategory(productId, categoryId, existing);

        UpdateProductResult result = service.execute(standaloneFullSyncCommand(
                productId,
                categoryId,
                UPDATED_SKU,
                List.of(),
                List.of()
        ));

        verify(productRepository).save(productCaptor.capture());
        ProductVariant savedVariant = productCaptor.getValue().getVariants().getFirst();

        assertThat(savedVariant.getId()).isEqualTo(variantId);
        assertThat(savedVariant.getSku()).isEqualTo(UPDATED_SKU);
        assertThat(result.variants()).containsExactly(new UpdateProductResult.VariantRef(VARIANT_ID, UPDATED_SKU));
        verifyNoInteractions(matrixCombinationService, matrixCombinationSynchronizer, matrixKeyGenerator);
    }

    @Test
    void handle_fullSyncStandaloneWithSyntheticVariationIds_keepsVariantId() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id variantId = new CommonId(VARIANT_ID);
        Product existing = productWithStandalone(productId, categoryId, variantId, STANDALONE_SKU);

        stubProductAndCategory(productId, categoryId, existing);

        UpdateProductCommand.Variation standaloneVariation = new UpdateProductCommand.Variation(
                new CommonId(StandaloneVariationFactory.TYPE_ID),
                new CommonId(StandaloneVariationFactory.OPTION_ID)
        );
        UpdateProductCommand.VariantType standaloneType = new UpdateProductCommand.VariantType(
                new CommonId(StandaloneVariationFactory.TYPE_ID),
                List.of(new UpdateProductCommand.VariantOption(
                        new CommonId(StandaloneVariationFactory.OPTION_ID),
                        "Default Title"
                ))
        );

        service.execute(standaloneFullSyncCommand(
                productId,
                categoryId,
                STANDALONE_SKU,
                List.of(standaloneVariation),
                List.of(standaloneType)
        ));

        verify(productRepository).save(productCaptor.capture());
        ProductVariant savedVariant = productCaptor.getValue().getVariants().getFirst();

        assertThat(savedVariant.getId()).isEqualTo(variantId);
        assertThat(savedVariant.getSku()).isEqualTo(STANDALONE_SKU);
        verifyNoInteractions(matrixCombinationService, matrixCombinationSynchronizer, matrixKeyGenerator);
    }

    @Test
    void handle_deferVariantDeletion_softDeletesSilentlyAndReturnsPendingIds() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id standaloneVariantId = new CommonId(VARIANT_ID);
        Id extraVariantId = new CommonId("variant-extra");
        Product existing = productWithStandalone(productId, categoryId, standaloneVariantId, STANDALONE_SKU);
        existing.addVariant(ProductVariant.create(
                extraVariantId,
                "SKU-EXTRA",
                List.of(new ProductVariation(new CommonId("opt-blue"), new CommonId("type-color")))
        ));
        existing.pullEvents();

        stubProductAndCategory(productId, categoryId, existing);

        UpdateProductCommand command = new UpdateProductCommand(
                productId,
                productId,
                "Old Name",
                categoryId,
                null,
                null,
                null,
                new UpdateProductCommand.VariantSync(
                        UpdateProductCommand.VariantSyncIntent.COLLAPSE_TO_STANDALONE,
                        List.of(new UpdateProductCommand.Variant(STANDALONE_SKU, null, "", List.of(), null)),
                        List.of()
                ),
                null,
                true,
                null
        );

        UpdateProductResult result = service.execute(command);

        verify(productRepository).save(productCaptor.capture());
        Product saved = productCaptor.getValue();
        assertThat(saved.findVariantById(extraVariantId))
                .isPresent()
                .hasValueSatisfying(v -> assertThat(v.isDeleted()).isTrue());
        assertThat(saved.pullEvents()).noneMatch(ProductVariantDeletedEvent.class::isInstance);
        assertThat(result.pendingRemovedVariantIds()).containsExactly("variant-extra");
        assertThat(result.variants()).containsExactly(new UpdateProductResult.VariantRef(VARIANT_ID, STANDALONE_SKU));
    }

    @Test
    void handle_collapseToStandaloneReusingDroppedVariantSku_updatesExistingVariantWithoutDuplicateSku() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id redVariantId = new CommonId("variant-red");
        Id blueVariantId = new CommonId("variant-blue");
        Product existing = Product.create(productId, productId, "Old Name", categoryId);
        existing.addVariant(ProductVariant.create(
                redVariantId,
                "SKU-SHARED",
                List.of(new ProductVariation(new CommonId("opt-red"), new CommonId("type-color")))
        ));
        existing.addVariant(ProductVariant.create(
                blueVariantId,
                "SKU-BLUE",
                List.of(new ProductVariation(new CommonId("opt-blue"), new CommonId("type-color")))
        ));
        existing.pullEvents();

        stubProductAndCategory(productId, categoryId, existing);
        when(idGenerator.generateId()).thenReturn(new CommonId("variant-generated"));
        when(idGenerator.convertIdFrom(StandaloneVariationFactory.OPTION_ID))
                .thenReturn(new CommonId(StandaloneVariationFactory.OPTION_ID));
        when(idGenerator.convertIdFrom(StandaloneVariationFactory.TYPE_ID))
                .thenReturn(new CommonId(StandaloneVariationFactory.TYPE_ID));

        UpdateProductCommand command = new UpdateProductCommand(
                productId,
                productId,
                "Old Name",
                categoryId,
                null,
                null,
                null,
                new UpdateProductCommand.VariantSync(
                        UpdateProductCommand.VariantSyncIntent.COLLAPSE_TO_STANDALONE,
                        List.of(new UpdateProductCommand.Variant("SKU-SHARED", null, "", List.of(), null)),
                        List.of()
                ),
                null,
                true,
                null
        );

        UpdateProductResult result = service.execute(command);

        verify(productRepository).save(productCaptor.capture());
        Product saved = productCaptor.getValue();
        ProductVariant reusedVariant = saved.findVariantById(redVariantId).orElseThrow();
        assertThat(reusedVariant.isActive()).isTrue();
        assertThat(reusedVariant.getSku()).isEqualTo("SKU-SHARED");
        assertThat(reusedVariant.getVariations()).containsExactly(new ProductVariation(
                new CommonId(StandaloneVariationFactory.OPTION_ID),
                new CommonId(StandaloneVariationFactory.TYPE_ID)
        ));
        assertThat(saved.findVariantById(blueVariantId))
                .isPresent()
                .hasValueSatisfying(v -> assertThat(v.isDeleted()).isTrue());
        assertThat(result.pendingRemovedVariantIds()).containsExactly("variant-blue");
        assertThat(result.variants()).containsExactly(new UpdateProductResult.VariantRef("variant-red", "SKU-SHARED"));
    }

    @Test
    void handle_reactivatingDeletedStandaloneVariant_setsStatusBackToActive() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id standaloneVariantId = new CommonId(VARIANT_ID);
        Product existing = Product.create(productId, productId, "Old Name", categoryId);
        existing.addVariant(new ProductVariant(
                standaloneVariantId,
                STANDALONE_SKU,
                null,
                ProductVariantStatus.DELETED,
                List.of(new ProductVariation(
                        new CommonId(StandaloneVariationFactory.OPTION_ID),
                        new CommonId(StandaloneVariationFactory.TYPE_ID)
                )),
                false,
                Set.of(),
                null,
                0L
        ));
        existing.pullEvents();

        stubProductAndCategory(productId, categoryId, existing);

        UpdateProductCommand command = new UpdateProductCommand(
                productId,
                productId,
                "Old Name",
                categoryId,
                null,
                null,
                null,
                new UpdateProductCommand.VariantSync(
                        UpdateProductCommand.VariantSyncIntent.COLLAPSE_TO_STANDALONE,
                        List.of(new UpdateProductCommand.Variant(STANDALONE_SKU, null, "", List.of(), null)),
                        List.of()
                ),
                null,
                true,
                null
        );

        UpdateProductResult result = service.execute(command);

        verify(productRepository).save(productCaptor.capture());
        ProductVariant savedVariant = productCaptor.getValue().findVariantById(standaloneVariantId).orElseThrow();
        assertThat(savedVariant.isActive()).isTrue();
        assertThat(result.variants()).containsExactly(new UpdateProductResult.VariantRef(VARIANT_ID, STANDALONE_SKU));
    }

    private void stubProductAndCategory(Id productId, Id categoryId, Product existing) {
        when(productRepository.find(productId, productId)).thenReturn(Optional.of(existing));
        when(categoryRepository.find(categoryId)).thenReturn(Optional.of(Category.createRoot(categoryId, "Category")));
    }

    private Product productWithStandalone(Id productId, Id categoryId, Id variantId, String sku) {
        Product product = Product.create(productId, productId, "Old Name", categoryId);
        product.addVariant(ProductVariant.create(
                variantId,
                sku,
                List.of(new ProductVariation(
                        new CommonId(StandaloneVariationFactory.OPTION_ID),
                        new CommonId(StandaloneVariationFactory.TYPE_ID)
                ))
        ));
        return product;
    }

    private Product publishableProduct(Id productId, Id categoryId, Id variantId) {
        Product product = Product.create(
                productId,
                productId,
                "Old Name",
                categoryId,
                null,
                null,
                null,
                List.of(Description.create(new CommonId("desc-1"), "Default", "Title", "A description")),
                List.of(new ProductMedia(
                        new CommonId("media-1"),
                        "merchants/m/products/p/1.jpg",
                        "http://minio/1.jpg",
                        "image/jpeg",
                        0
                ))
        );
        product.addVariant(ProductVariant.create(
                variantId,
                STANDALONE_SKU,
                List.of(new ProductVariation(
                        new CommonId(StandaloneVariationFactory.OPTION_ID),
                        new CommonId(StandaloneVariationFactory.TYPE_ID)
                ))
        ));
        return product;
    }

    private UpdateProductCommand standaloneFullSyncCommand(
            Id productId,
            Id categoryId,
            String sku,
            List<UpdateProductCommand.Variation> variations,
            List<UpdateProductCommand.VariantType> variantTypes
    ) {
        return new UpdateProductCommand(
                productId,
                productId,
                "Old Name",
                categoryId,
                null,
                null,
                null,
                new UpdateProductCommand.VariantSync(
                        UpdateProductCommand.VariantSyncIntent.FULL_SYNC,
                        List.of(new UpdateProductCommand.Variant(sku, null, "", variations, null)),
                        variantTypes
                ),
                null,
                false,
                null
        );
    }
}
