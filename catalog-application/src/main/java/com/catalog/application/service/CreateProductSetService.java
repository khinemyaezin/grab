package com.catalog.application.service;

import com.catalog.application.exception.CatalogCommandHandlerError;
import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.write.CreateProductSetCommand;
import com.catalog.application.model.write.CreateProductSetResult;
import com.catalog.application.port.inbound.CreateProductSetUseCase;
import com.catalog.domain.aggregate.Category;
import com.catalog.domain.aggregate.Product;
import com.catalog.domain.aggregate.ProductVariant;
import com.catalog.domain.port.outbound.CategoryRepository;
import com.catalog.domain.port.outbound.ProductRepository;
import com.catalog.domain.service.MatrixCombinationService;
import com.catalog.domain.service.MatrixKeyGenerator;
import com.catalog.domain.service.SkuGenerator;
import com.catalog.domain.service.dto.VariantOptionSelection;
import com.catalog.domain.service.dto.VariantTypeSelection;
import com.catalog.domain.valueobject.ListingCondition;
import com.catalog.domain.valueobject.ProductVariation;
import com.catalog.domain.valueobject.VariantCombination;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

public class CreateProductSetService implements CreateProductSetUseCase {
    private static final Logger log = Loggers.getLogger(CreateProductSetService.class);
    private static final int MAX_AUTO_SKU_ATTEMPTS = 10;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final UniqueSlugResolver uniqueSlugResolver;
    private final IdGenerator idGenerator;
    private final SkuGenerator skuGenerator;
    private final MatrixCombinationService matrixCombinationService;
    private final MatrixKeyGenerator matrixKeyGenerator;
    private final CategoryEligibilityValidator categoryEligibilityValidator;

    public CreateProductSetService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            UniqueSlugResolver uniqueSlugResolver,
            IdGenerator idGenerator,
            SkuGenerator skuGenerator,
            MatrixCombinationService matrixCombinationService,
            MatrixKeyGenerator matrixKeyGenerator,
            CategoryEligibilityValidator categoryEligibilityValidator
    ) {
        this.productRepository = Objects.requireNonNull(productRepository, "productRepository");
        this.categoryRepository = Objects.requireNonNull(categoryRepository, "categoryRepository");
        this.uniqueSlugResolver = Objects.requireNonNull(uniqueSlugResolver, "uniqueSlugResolver");
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator");
        this.skuGenerator = Objects.requireNonNull(skuGenerator, "skuGenerator");
        this.matrixCombinationService = Objects.requireNonNull(matrixCombinationService, "matrixCombinationService");
        this.matrixKeyGenerator = Objects.requireNonNull(matrixKeyGenerator, "matrixKeyGenerator");
        this.categoryEligibilityValidator = Objects.requireNonNull(categoryEligibilityValidator, "categoryEligibilityValidator");
    }

    @Override
    public CreateProductSetResult execute(CreateProductSetCommand command) {
        Id merchantId = command.merchantId();
        CreateProductSetCommand.Product productInput = command.product();
        log.debug("Handling SaveProductCommand for product: {}", productInput.name());

        Category category = findCategoryOrElseThrow(productInput.categoryId());
        categoryEligibilityValidator.validate(category, merchantId);

        Product product = createProductDraft(merchantId, productInput);
        List<ProductVariant> variants = buildVariants(merchantId, productInput.name(), productInput.variants(), command.variantTypes());
        validateSkuAvailability(merchantId, variants);
        addVariants(product, variants);

        productRepository.save(product);

        log.info("Product saved successfully with {} variants", product.getVariants().size());

        List<CreateProductSetResult.VariantRef> variantRefs = product.getVariants().stream()
                .map(variant -> new CreateProductSetResult.VariantRef(
                        variant.getId().getValue(),
                        variant.getSku()
                ))
                .toList();
        String statusName = product.getStatus() == null ? null : product.getStatus().name();
        return new CreateProductSetResult(
                product.getId().getValue(),
                variantRefs,
                statusName
        );
    }

    private List<VariantTypeSelection> convertToVariantTypeSelectionList(List<CreateProductSetCommand.VariantType> variantTypes) {
        if (variantTypes == null || variantTypes.isEmpty()) {
            return List.of();
        }
        return variantTypes.stream()
                .map(variantType -> new VariantTypeSelection(
                        idGenerator.convertIdFrom(variantType.typeId()),
                        variantType.options().stream()
                                .map(option -> new VariantOptionSelection(
                                        idGenerator.convertIdFrom(option.optionId()),
                                        idGenerator.convertIdFrom(variantType.typeId())))
                                .toList()
                ))
                .toList();
    }

    private Product createProductDraft(Id commandMerchantId, CreateProductSetCommand.Product product) {
        Id productId = idGenerator.generateId();
        String slug = uniqueSlugResolver.resolve(commandMerchantId, product.slug(), product.name(), null);
        ListingCondition condition = ListingConditionParser.parseOrDefault(product.condition(), ListingCondition.NEW);
        return Product.create(
                productId,
                commandMerchantId,
                product.name(),
                product.categoryId(),
                condition,
                product.conditionNote(),
                slug,
                List.of(),
                List.of()
        );
    }

    private Category findCategoryOrElseThrow(Id categoryId) {
        return categoryRepository.find(categoryId).orElseThrow(() -> new CatalogServiceException(
                new CatalogServiceError.CategoryNotFound(categoryId.getValue())
        ));
    }

    private List<ProductVariant> buildVariants(
            Id merchantId,
            String productName,
            List<CreateProductSetCommand.Variant> overrideVariants,
            List<CreateProductSetCommand.VariantType> variantTypes
    ) {
        if (variantTypes == null || variantTypes.isEmpty()) {
            log.info("No variant types specified");
            return List.of(fallbackToStandaloneVariant(merchantId, productName, overrideVariants));
        }

        List<VariantTypeSelection> variantTypeSelections = convertToVariantTypeSelectionList(variantTypes);
        List<VariantCombination> combinations = generateVariantCombinations(variantTypeSelections);
        Map<String, VariantCombination> combinationMapByMatrixKey = buildCombinationMap(combinations);
        return buildTargetVariants(merchantId, productName, overrideVariants, combinationMapByMatrixKey);
    }

    private List<ProductVariant> buildTargetVariants(
            Id merchantId,
            String productName,
            List<CreateProductSetCommand.Variant> overrides,
            Map<String, VariantCombination> combinationResultMap
    ) {
        List<ProductVariant> resultVariants = new ArrayList<>(overrides.size());
        for (CreateProductSetCommand.Variant overrideVariant : overrides) {
            ProductVariant targetVariant = resolveOrCreateVariant(merchantId, productName, overrideVariant, combinationResultMap);
            resultVariants.add(targetVariant);
        }
        return resultVariants;
    }

    private ProductVariant resolveOrCreateVariant(
            Id merchantId,
            String productName,
            CreateProductSetCommand.Variant overrideVariant,
            Map<String, VariantCombination> combinationResultMap
    ) {
        List<ProductVariation> variations = convertToProductVariations(overrideVariant.variations());
        String overrideMatrixKey = matrixKeyGenerator.generateKey(variations);
        VariantCombination combination = combinationResultMap.get(overrideMatrixKey);

        if (combination == null) {
            log.error("Override variant with matrixKey={} does not match any generated combination", overrideMatrixKey);
            throw new CatalogServiceException(
                    new CatalogCommandHandlerError.VariantOverrideCombinationNotFound(overrideMatrixKey)
            );
        }

        return createVariant(merchantId, productName, overrideVariant, combination.variations());
    }

    private List<ProductVariation> convertToProductVariations(List<CreateProductSetCommand.Variation> variations) {
        return variations.stream()
                .map(variation -> new ProductVariation(variation.optionId(), variation.typeId()))
                .toList();
    }

    private List<VariantCombination> generateVariantCombinations(List<VariantTypeSelection> variantTypes) {
        List<List<VariantOptionSelection>> combinations = matrixCombinationService.generateMatrixCombination(variantTypes);
        return mapVariantCombinations(combinations);
    }

    private List<VariantCombination> mapVariantCombinations(List<List<VariantOptionSelection>> combinations) {
        return combinations.stream()
                .map(options -> new VariantCombination(
                        options.stream()
                                .map(optionSelection -> new ProductVariation(
                                        optionSelection.valueId(),
                                        optionSelection.typeId()
                                ))
                                .toList()
                ))
                .toList();
    }

    private Map<String, VariantCombination> buildCombinationMap(List<VariantCombination> variantCombinations) {
        if (variantCombinations == null) {
            return Map.of();
        }
        return variantCombinations.stream()
                .collect(Collectors.toMap(
                        combination -> matrixKeyGenerator.generateKey(combination.variations()),
                        Function.identity()
                ));
    }

    private ProductVariant createVariant(
            Id merchantId,
            String productName,
            CreateProductSetCommand.Variant inputVariant,
            List<ProductVariation> variations
    ) {
        Id variantId = idGenerator.generateId();
        String sku = hasText(inputVariant.sku())
                ? inputVariant.sku().trim()
                : generateUniqueSku(merchantId, productName, variations);
        boolean manageInventory = Boolean.TRUE.equals(inputVariant.manageInventory());
        return ProductVariant.create(variantId, sku, inputVariant.barcode(), variations, manageInventory);
    }

    private ProductVariant fallbackToStandaloneVariant(
            Id merchantId,
            String productName,
            List<CreateProductSetCommand.Variant> overrideVariants
    ) {
        CreateProductSetCommand.Variant defVariant = overrideVariants.stream().findFirst().orElse(null);
        return createStandaloneVariant(merchantId, productName, defVariant);
    }

    private ProductVariant createStandaloneVariant(
            Id merchantId,
            String productName,
            CreateProductSetCommand.Variant variant
    ) {
        List<ProductVariation> variations = StandaloneVariationFactory.create(idGenerator);
        String sku = variant != null && hasText(variant.sku())
                ? variant.sku().trim()
                : generateUniqueSku(merchantId, productName, variations);
        String barcode = variant == null ? null : variant.barcode();
        boolean manageInventory = Boolean.TRUE.equals(variant == null ? null : variant.manageInventory());
        return ProductVariant.create(idGenerator.generateId(), sku, barcode, variations, manageInventory);
    }

    private String generateUniqueSku(Id merchantId, String productName, List<ProductVariation> variations) {
        SkuGenerator.Context context = new SkuGenerator.Context(productName, variations);
        String candidate = skuGenerator.generate(context);
        if (merchantId == null) {
            return candidate;
        }
        int attempts = 1;
        while (productRepository.isSkuTaken(merchantId, candidate, null) && attempts < MAX_AUTO_SKU_ATTEMPTS) {
            candidate = skuGenerator.generate(context);
            attempts++;
        }
        return candidate;
    }

    private void addVariants(Product product, List<ProductVariant> variants) {
        for (ProductVariant variant : variants) {
            product.addVariant(variant);
        }
    }

    private void validateSkuAvailability(Id merchantId, List<ProductVariant> variants) {
        for (ProductVariant variant : variants) {
            String sku = variant.getSku();
            if (productRepository.isSkuTaken(merchantId, sku, null)) {
                throw new CatalogServiceException(
                        new CatalogServiceError.SkuAlreadyExists(sku)
                );
            }
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
