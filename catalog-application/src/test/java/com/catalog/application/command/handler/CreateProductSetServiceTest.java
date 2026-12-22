package com.catalog.application.command.handler;

import com.catalog.application.service.CreateProductSetService;

import com.catalog.domain.service.MatrixCombinationService;

import com.catalog.domain.aggregate.Category;
import com.catalog.domain.aggregate.Product;
import com.catalog.domain.event.ProductVariantAddedEvent;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.service.SkuGenerator;
import com.catalog.domain.service.MatrixCombinationSynchronizer;
import com.catalog.domain.service.MatrixKeyGenerator;
import com.catalog.domain.service.dto.VariantOptionSelection;
import com.catalog.domain.valueobject.ListingCapability;
import com.catalog.domain.valueobject.ProductStatus;
import com.catalog.domain.valueobject.ProductVariantStatus;
import com.catalog.domain.valueobject.ProductVariation;
import com.catalog.domain.port.outbound.CategoryRepository;
import com.catalog.domain.port.outbound.ProductRepository;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.catalog.application.model.write.CreateProductSetCommand;
import com.catalog.application.model.write.CreateProductSetResult;
import com.grab.framework.exception.ErrorCategory;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateProductSetServiceTest {

    private static final String PRODUCT_ID = "product-123";
    private static final String CATEGORY_ID = "category-456";
    private static final String VARIANT_ID = "variant-789";
    private static final String COLOR_TYPE_ID = "color-type-001";
    private static final String RED_OPTION_ID = "red-option-001";
    private static final String RED_MATRIX_KEY = "color:red";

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

    private CreateProductSetService service;

    @BeforeEach
    void setUp() {
        service = new CreateProductSetService(
                productRepository,
                categoryRepository,
                uniqueSlugResolver,
                idGenerator,
                skuGenerator,
                matrixCombinationService,
                matrixKeyGenerator,
                new CategoryEligibilityValidator(id -> EnumSet.allOf(ListingCapability.class))
        );
    }

    @Test
    void handle_withVariantTypesMaterializesMatchingMatrixVariants() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id variantId = new CommonId(VARIANT_ID);
        Id colorTypeId = new CommonId(COLOR_TYPE_ID);
        Id redOptionId = new CommonId(RED_OPTION_ID);
        ProductVariation redVariation = new ProductVariation(redOptionId, colorTypeId);

        CreateProductSetCommand command = new CreateProductSetCommand(
                categoryId,
                new CreateProductSetCommand.Product(
                        "Product with Variants",
                        categoryId,
                        null,
                        null,
                        null,
                        null,
                        List.of(new CreateProductSetCommand.Variant(
                                "SKU-RED-001",
                                null,
                                List.of(new CreateProductSetCommand.Variation(redOptionId, colorTypeId)),
                                null
                        ))
                ),
                List.of(new CreateProductSetCommand.VariantType(
                        COLOR_TYPE_ID,
                        List.of(new CreateProductSetCommand.VariantOption(RED_OPTION_ID))
                ))
        );

        when(categoryRepository.find(categoryId)).thenReturn(Optional.of(Category.createRoot(categoryId, "Category")));
        when(uniqueSlugResolver.resolve(categoryId, null, "Product with Variants", null)).thenReturn("product-with-variants");
        when(idGenerator.generateId()).thenReturn(productId, variantId);
        when(idGenerator.convertIdFrom(anyString())).thenAnswer(invocation -> new CommonId(invocation.getArgument(0, String.class)));
        when(matrixCombinationService.generateMatrixCombination(anyList())).thenReturn(List.of(
                List.of(new VariantOptionSelection(redOptionId, colorTypeId))
        ));
        when(matrixKeyGenerator.generateKey(List.of(redVariation))).thenReturn(RED_MATRIX_KEY);
        when(productRepository.isSkuTaken(eq(categoryId), eq("SKU-RED-001"), isNull())).thenReturn(false);

        CreateProductSetResult result = service.execute(command);

        verify(productRepository).save(productCaptor.capture());
        Product savedProduct = productCaptor.getValue();

        assertThat(result.productId()).isEqualTo(PRODUCT_ID);
        assertThat(result.variants()).containsExactly(new CreateProductSetResult.VariantRef(VARIANT_ID, "SKU-RED-001"));
        assertThat(savedProduct.getId()).isEqualTo(productId);
        assertThat(savedProduct.getSlug()).isEqualTo("product-with-variants");
        assertThat(savedProduct.getVariants()).hasSize(1);
        assertThat(savedProduct.getVariants().getFirst().getId()).isEqualTo(variantId);
        assertThat(savedProduct.getVariants().getFirst().getSku()).isEqualTo("SKU-RED-001");
        assertThat(savedProduct.getVariants().getFirst().getStatus()).isEqualTo(ProductVariantStatus.ACTIVE);
        assertThat(savedProduct.getVariants().getFirst().getVariations()).containsExactly(redVariation);
        assertThat(savedProduct.getVariants().getFirst().isManageInventory()).isFalse();
    }

    @Test
    void handle_categoryNotFoundThrows() {
        Id categoryId = new CommonId(CATEGORY_ID);
        CreateProductSetCommand command = new CreateProductSetCommand(
                categoryId,
                new CreateProductSetCommand.Product(
                        "Product",
                        categoryId,
                        null,
                        null,
                        null,
                        null,
                        List.of()
                ),
                List.of()
        );

        when(categoryRepository.find(categoryId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(exception -> assertThat(((CatalogServiceException) exception).getMessageSource().code())
                        .isEqualTo("cat.service.category.not_found"));
    }

    @Test
    void handle_noVariantTypes_createsDefaultVariant() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id generatedVariantId = new CommonId(VARIANT_ID);

        CreateProductSetCommand command = new CreateProductSetCommand(
                categoryId,
                new CreateProductSetCommand.Product(
                        "Simple Product",
                        categoryId,
                        null,
                        null,
                        null,
                        null,
                        List.of()
                ),
                List.of()
        );

        when(categoryRepository.find(categoryId)).thenReturn(Optional.of(Category.createRoot(categoryId, "Category")));
        when(uniqueSlugResolver.resolve(categoryId, null, "Simple Product", null)).thenReturn("simple-product");
        when(idGenerator.generateId()).thenReturn(productId, generatedVariantId);
        when(idGenerator.convertIdFrom(anyString())).thenAnswer(invocation -> new CommonId(invocation.getArgument(0, String.class)));
        when(skuGenerator.generate(any())).thenReturn("SMP");
        when(productRepository.isSkuTaken(eq(categoryId), eq("SMP"), isNull())).thenReturn(false);

        CreateProductSetResult result = service.execute(command);

        verify(productRepository).save(productCaptor.capture());
        Product savedProduct = productCaptor.getValue();

        assertThat(result.productId()).isEqualTo(PRODUCT_ID);
        assertThat(result.variants()).containsExactly(new CreateProductSetResult.VariantRef(VARIANT_ID, "SMP"));
        assertThat(savedProduct.getVariants()).hasSize(1);
        assertThat(savedProduct.getVariants().getFirst().getId()).isEqualTo(generatedVariantId);
        assertThat(savedProduct.getVariants().getFirst().getSku()).isEqualTo("SMP");
        assertThat(savedProduct.getVariants().getFirst().getVariations()).hasSize(1);
        assertThat(savedProduct.getVariants().getFirst().getVariations().iterator().next().getTypeId().getValue())
                .isEqualTo(StandaloneVariationFactory.TYPE_ID);
        assertThat(savedProduct.getVariants().getFirst().getVariations().iterator().next().getOptionId().getValue())
                .isEqualTo(StandaloneVariationFactory.OPTION_ID);
        assertThat(savedProduct.getVariants().getFirst().getStatus()).isEqualTo(ProductVariantStatus.ACTIVE);
        verifyNoInteractions(matrixCombinationService, matrixCombinationSynchronizer, matrixKeyGenerator);
    }

    @Test
    void handle_standaloneOverride_persistsManageInventoryFalse() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id generatedVariantId = new CommonId(VARIANT_ID);

        CreateProductSetCommand command = new CreateProductSetCommand(
                categoryId,
                new CreateProductSetCommand.Product(
                        "Digital Product",
                        categoryId,
                        null,
                        null,
                        null,
                        null,
                        List.of(new CreateProductSetCommand.Variant("SKU-DIGITAL", null, List.of(), false))
                ),
                List.of()
        );

        when(categoryRepository.find(categoryId)).thenReturn(Optional.of(Category.createRoot(categoryId, "Category")));
        when(uniqueSlugResolver.resolve(categoryId, null, "Digital Product", null)).thenReturn("digital-product");
        when(idGenerator.generateId()).thenReturn(productId, generatedVariantId);
        when(idGenerator.convertIdFrom(anyString())).thenAnswer(invocation -> new CommonId(invocation.getArgument(0, String.class)));
        when(productRepository.isSkuTaken(eq(categoryId), eq("SKU-DIGITAL"), isNull())).thenReturn(false);

        service.execute(command);

        verify(productRepository).save(productCaptor.capture());
        assertThat(productCaptor.getValue().getVariants().getFirst().isManageInventory()).isFalse();
        assertThat(productCaptor.getValue().pullEvents())
                .filteredOn(event -> event instanceof ProductVariantAddedEvent)
                .first()
                .extracting(event -> ((ProductVariantAddedEvent) event).manageInventory())
                .isEqualTo(false);
    }

    @Test
    void handle_duplicateMatrixKeysInRequest_throwsIllegalStateException() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id colorTypeId = new CommonId(COLOR_TYPE_ID);
        Id redOptionId = new CommonId(RED_OPTION_ID);

        CreateProductSetCommand command = new CreateProductSetCommand(
                categoryId,
                new CreateProductSetCommand.Product(
                        "Product with Variants",
                        categoryId,
                        null,
                        null,
                        null,
                        null,
                        List.of(
                                new CreateProductSetCommand.Variant(
                                        "SKU-RED-001",
                                        null,
                                        List.of(new CreateProductSetCommand.Variation(redOptionId, colorTypeId)),
                                        null
                                ),
                                new CreateProductSetCommand.Variant(
                                        "SKU-RED-002",
                                        null,
                                        List.of(new CreateProductSetCommand.Variation(redOptionId, colorTypeId)),
                                        null
                                )
                        )
                ),
                List.of(new CreateProductSetCommand.VariantType(
                        COLOR_TYPE_ID,
                        List.of(new CreateProductSetCommand.VariantOption(RED_OPTION_ID))
                ))
        );
        when(matrixKeyGenerator.generateKey(anyList())).thenReturn(RED_MATRIX_KEY);
        when(categoryRepository.find(categoryId)).thenReturn(Optional.of(Category.createRoot(categoryId, "Category")));
        when(uniqueSlugResolver.resolve(categoryId, null, "Product with Variants", null)).thenReturn("product-with-variants");
        when(idGenerator.generateId()).thenReturn(productId);
        when(idGenerator.convertIdFrom(anyString())).thenAnswer(invocation -> new CommonId(invocation.getArgument(0, String.class)));
        when(matrixCombinationService.generateMatrixCombination(anyList())).thenReturn(List.of(
                List.of(new VariantOptionSelection(redOptionId, colorTypeId))
        ));

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(CatalogDomainValidationException.class);
    }

    @Test
    void handle_skuAlreadyTakenForMerchant_throwsConflict() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id variantId = new CommonId(VARIANT_ID);
        Id colorTypeId = new CommonId(COLOR_TYPE_ID);
        Id redOptionId = new CommonId(RED_OPTION_ID);
        ProductVariation redVariation = new ProductVariation(redOptionId, colorTypeId);

        CreateProductSetCommand command = new CreateProductSetCommand(
                categoryId,
                new CreateProductSetCommand.Product(
                        "Product with Variants",
                        categoryId,
                        null,
                        null,
                        null,
                        null,
                        List.of(new CreateProductSetCommand.Variant(
                                "SKU-RED-001",
                                null,
                                List.of(new CreateProductSetCommand.Variation(redOptionId, colorTypeId)),
                                null
                        ))
                ),
                List.of(new CreateProductSetCommand.VariantType(
                        COLOR_TYPE_ID,
                        List.of(new CreateProductSetCommand.VariantOption(RED_OPTION_ID))
                ))
        );

        when(categoryRepository.find(categoryId)).thenReturn(Optional.of(Category.createRoot(categoryId, "Category")));
        when(uniqueSlugResolver.resolve(categoryId, null, "Product with Variants", null)).thenReturn("product-with-variants");
        when(idGenerator.generateId()).thenReturn(productId, variantId);
        when(idGenerator.convertIdFrom(anyString())).thenAnswer(invocation -> new CommonId(invocation.getArgument(0, String.class)));
        when(matrixCombinationService.generateMatrixCombination(anyList())).thenReturn(List.of(
                List.of(new VariantOptionSelection(redOptionId, colorTypeId))
        ));
        when(matrixKeyGenerator.generateKey(List.of(redVariation))).thenReturn(RED_MATRIX_KEY);
        when(productRepository.isSkuTaken(eq(categoryId), eq("SKU-RED-001"), isNull())).thenReturn(true);

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(exception -> {
                    CatalogServiceException typed = (CatalogServiceException) exception;
                    assertThat(typed.getMessageSource().code()).isEqualTo("cat.service.variant.sku_already_exists");
                    assertThat(typed.getMessageSource().kind()).isEqualTo(ErrorCategory.CONFLICT);
                });
    }

    @Test
    void handle_requestedActive_staysDraftUntilApplyStatus() {
        Id productId = new CommonId(PRODUCT_ID);
        Id categoryId = new CommonId(CATEGORY_ID);
        Id generatedVariantId = new CommonId(VARIANT_ID);

        CreateProductSetCommand command = new CreateProductSetCommand(
                categoryId,
                new CreateProductSetCommand.Product(
                        "Simple Product",
                        categoryId,
                        null,
                        null,
                        null,
                        "ACTIVE",
                        List.of()
                ),
                List.of()
        );

        when(categoryRepository.find(categoryId)).thenReturn(Optional.of(Category.createRoot(categoryId, "Category")));
        when(uniqueSlugResolver.resolve(categoryId, null, "Simple Product", null)).thenReturn("simple-product");
        when(idGenerator.generateId()).thenReturn(productId, generatedVariantId);
        when(idGenerator.convertIdFrom(anyString())).thenAnswer(invocation -> new CommonId(invocation.getArgument(0, String.class)));
        when(skuGenerator.generate(any())).thenReturn("SMP");
        when(productRepository.isSkuTaken(eq(categoryId), eq("SMP"), isNull())).thenReturn(false);

        CreateProductSetResult result = service.execute(command);

        verify(productRepository).save(productCaptor.capture());
        assertThat(productCaptor.getValue().getStatus()).isEqualTo(ProductStatus.DRAFT);
        assertThat(result.status()).isEqualTo("DRAFT");
    }
}
