package com.catalog.application.service;

import com.catalog.application.port.inbound.UpdateProductUseCase;

import com.catalog.domain.aggregate.*;
import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.port.outbound.CategoryRepository;
import com.catalog.domain.port.outbound.ProductRepository;
import com.catalog.domain.service.SkuGenerator;
import com.catalog.domain.service.MatrixCombinationService;
import com.catalog.domain.service.MatrixCombinationSynchronizer;
import com.catalog.domain.service.MatrixKeyGenerator;
import com.catalog.domain.service.dto.VariantOptionSelection;
import com.catalog.domain.service.dto.VariantTypeSelection;
import com.catalog.domain.valueobject.*;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.catalog.application.model.write.GetProductPayload;
import com.catalog.application.model.write.ProductBeforeSnapshot;
import com.catalog.application.model.write.UpdateProductCommand;
import com.catalog.application.model.write.UpdateProductResult;
import com.catalog.application.exception.CatalogCommandHandlerError;
import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class UpdateProductService implements UpdateProductUseCase {

    private static final Logger log = Loggers.getLogger(UpdateProductService.class);

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final UniqueSlugResolver uniqueSlugResolver;
    private final IdGenerator idGenerator;
    private final SkuGenerator skuGenerator;
    private final MatrixCombinationService matrixCombinationService;
    private final MatrixCombinationSynchronizer matrixCombinationSynchronizer;
    private final MatrixKeyGenerator matrixKeyGenerator;
    private final CategoryEligibilityValidator categoryEligibilityValidator;

    public UpdateProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            UniqueSlugResolver uniqueSlugResolver,
            IdGenerator idGenerator,
            SkuGenerator skuGenerator,
            MatrixCombinationService matrixCombinationService,
            MatrixCombinationSynchronizer matrixCombinationSynchronizer,
            MatrixKeyGenerator matrixKeyGenerator,
            CategoryEligibilityValidator categoryEligibilityValidator
    ) {
        this.productRepository = Objects.requireNonNull(productRepository, "productRepository");
        this.categoryRepository = Objects.requireNonNull(categoryRepository, "categoryRepository");
        this.uniqueSlugResolver = Objects.requireNonNull(uniqueSlugResolver, "uniqueSlugResolver");
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator");
        this.skuGenerator = Objects.requireNonNull(skuGenerator, "skuGenerator");
        this.matrixCombinationService = Objects.requireNonNull(matrixCombinationService, "matrixCombinationService");
        this.matrixCombinationSynchronizer = Objects.requireNonNull(matrixCombinationSynchronizer, "matrixCombinationSynchronizer");
        this.matrixKeyGenerator = Objects.requireNonNull(matrixKeyGenerator, "matrixKeyGenerator");
        this.categoryEligibilityValidator = Objects.requireNonNull(categoryEligibilityValidator, "categoryEligibilityValidator");
    }

    @Override
    public UpdateProductResult execute(UpdateProductCommand command) {
        log.debug("Handling UpdateProductCommand for productId={}", command.productId());

        Product product = findProductOrElseThrow(command.productId(), command.merchantId());
        if (command.expectedProductVersion() != null && command.expectedProductVersion() != product.getVersion()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.ConcurrentModification("Product", product.getId().getValue()),
                    "Product was modified concurrently."
            );
        }
        Category category = findCategoryOrElseThrow(command.categoryId());
        categoryEligibilityValidator.validate(category, command.merchantId());

        ProductBeforeSnapshot beforeSnapshot = captureBeforeSnapshot(product);
        ProductMetadata next = getProductMetadata(command, product, category);

        product.updateMetadata(next);
        List<String> pendingRemovedVariantIds = applyVariantSync(product, command);

        productRepository.save(product);

        List<UpdateProductResult.VariantRef> variants = product.getVariants().stream()
                .filter(ProductVariant::isActive)
                .map(variant -> new UpdateProductResult.VariantRef(
                        variant.getId().getValue(),
                        variant.getSku()
                ))
                .toList();

        return new UpdateProductResult(
                product.getId().getValue(),
                product.getName(),
                product.getCategoryId() != null ? product.getCategoryId().getValue() : "",
                product.getListingCondition() != null ? product.getListingCondition().name() : null,
                product.getConditionNote(),
                product.getStatus() != null ? product.getStatus().name() : null,
                product.getSlug(),
                mapPayloadDescriptions(product.getDescriptions()),
                mapPayloadMedias(product.getMedias()),
                variants,
                beforeSnapshot,
                pendingRemovedVariantIds
        );
    }

    private Product findProductOrElseThrow(Id productId, Id merchantId) {
        return productRepository.find(productId, merchantId)
                .orElseThrow(() -> new CatalogServiceException(
                        new CatalogServiceError.ProductNotFound(productId.getValue())
                ));
    }

    private Category findCategoryOrElseThrow(Id categoryId) {
        return categoryRepository.find(categoryId).orElseThrow(() -> new CatalogServiceException(
                new CatalogServiceError.CategoryNotFound(categoryId.getValue())
        ));
    }

    private ProductMetadata getProductMetadata(UpdateProductCommand command, Product existingProduct, Category category) {
        ProductMetadata current = existingProduct.metadata();
        ListingCondition nextCondition = ListingConditionParser.parseOrDefault(command.condition(), current.condition());
        String nextConditionNote = command.conditionNote() != null
                ? command.conditionNote()
                : current.conditionNote();
        return new ProductMetadata(
                command.name() != null ? command.name() : current.name(),
                category.getId(),
                nextCondition,
                nextConditionNote,
                resolveSlug(command, existingProduct)
        );
    }

    private List<String> applyVariantSync(Product product, UpdateProductCommand command) {
        UpdateProductCommand.VariantSync variantSync = command.variantSync();
        UpdateProductCommand.VariantSyncIntent intent =
                Objects.isNull(variantSync) || Objects.isNull(variantSync.intent())
                        ? UpdateProductCommand.VariantSyncIntent.LEAVE_AS_IS
                        : variantSync.intent();

        return switch (intent) {
            case COLLAPSE_TO_STANDALONE -> syncProductVariants(
                    product,
                    List.of(resolveStandaloneVariant(product, command)),
                    command.deferVariantDeletion()
            );
            case FULL_SYNC -> handleFullSync(product, command);
            case LEAVE_AS_IS -> List.of();
        };
    }

    private List<String> handleFullSync(Product product, UpdateProductCommand command) {
        UpdateProductCommand.VariantSync variantSync = command.variantSync();
        if (variantSync.overrides() == null || variantSync.overrides().isEmpty()) {
            throw new CatalogServiceException(
                    new CatalogServiceError.EmptyVariantOverrides(UpdateProductCommand.VariantSyncIntent.FULL_SYNC.name())
            );
        }

        if (isStandaloneFullSync(variantSync)) {
            return syncProductVariants(
                    product,
                    List.of(resolveStandaloneVariant(product, command)),
                    command.deferVariantDeletion()
            );
        }

        List<VariantTypeSelection> variantTypes = resolveVariantTypes(variantSync);
        List<VariantCombination> variantCombinations = generateVariantCombinations(variantTypes);
        Map<String, MatrixCombinationSynchronizer.VariantCombinationResult> combinationResultMap =
                buildCombinationResultMap(product, variantCombinations);

        List<ProductVariant> resultVariants = buildTargetVariants(product, variantSync.overrides(), combinationResultMap);
        return syncProductVariants(product, resultVariants, command.deferVariantDeletion());
    }

    private List<VariantTypeSelection> resolveVariantTypes(UpdateProductCommand.VariantSync variantSync) {
        if (variantSync.variantTypes() == null || variantSync.variantTypes().isEmpty()) {
            log.error("handleFullSync: variantTypes is null or empty during full sync");
            log.info("Falling back to overrides for variant type selection");
            return getVariantTypeSelectionList(variantSync.overrides());
        }
        return mapVariantTypeSelectionList(variantSync.variantTypes());
    }

    private List<VariantCombination> generateVariantCombinations(List<VariantTypeSelection> variantTypes) {
        List<List<VariantOptionSelection>> combinations = matrixCombinationService.generateMatrixCombination(variantTypes);
        return mapVariantCombinations(combinations);
    }

    private Map<String, MatrixCombinationSynchronizer.VariantCombinationResult> buildCombinationResultMap(
            Product product, List<VariantCombination> variantCombinations) {
        List<MatrixCombinationSynchronizer.VariantCombinationResult> syncResults =
                matrixCombinationSynchronizer.syncMatrixCombination(product.getVariants(), variantCombinations);
        return getOverrideVariantMapByMatrixKey(syncResults);
    }

    private List<ProductVariant> buildTargetVariants(
            Product product,
            List<UpdateProductCommand.Variant> overrides,
            Map<String, MatrixCombinationSynchronizer.VariantCombinationResult> combinationResultMap) {
        
        List<ProductVariant> resultVariants = new ArrayList<>(overrides.size());
        
        for (UpdateProductCommand.Variant overrideVariant : overrides) {
            ProductVariant targetVariant = resolveOrCreateVariant(product, overrideVariant, combinationResultMap);
            resultVariants.add(targetVariant);
        }
        
        return resultVariants;
    }

    private ProductVariant resolveOrCreateVariant(
            Product product,
            UpdateProductCommand.Variant overrideVariant,
            Map<String, MatrixCombinationSynchronizer.VariantCombinationResult> combinationResultMap) {
        
        MatrixCombinationSynchronizer.VariantCombinationResult combinationResult =
                combinationResultMap.get(overrideVariant.matrixKey());

        if (combinationResult == null) {
            log.error("Override variant with matrixKey={} does not match any generated combination", overrideVariant.matrixKey());
            throw new CatalogServiceException(
                    new CatalogCommandHandlerError.VariantOverrideCombinationNotFound(overrideVariant.matrixKey())
            );
        }

        if (Objects.equals(combinationResult.matchedType(),
                MatrixCombinationSynchronizer.VariantCombinationResult.MatchedType.UNCHANGED)) {
            ProductVariant existingVariant = combinationResult.productVariants().getFirst();

            String nextBarcode = overrideVariant.barcode() != null
                    ? overrideVariant.barcode()
                    : existingVariant.getBarcode();
            return new ProductVariant(
                    existingVariant.getId(),
                    overrideVariant.sku(),
                    nextBarcode,
                    ProductVariantStatus.ACTIVE,
                    new ArrayList<>(existingVariant.getVariations()),
                    Boolean.TRUE.equals(overrideVariant.manageInventory()),
                    existingVariant.getMediaIds(),
                    existingVariant.getThumbnailMediaId(),
                    existingVariant.getVersion()
            );
        }

        return createVariant(
                product.getName(),
                overrideVariant,
                combinationResult.variantCombination().variations()
        );
    }

    private ProductVariant createVariant(String productName, UpdateProductCommand.Variant overrideVariant, List<ProductVariation> variations) {
        Id variantId = idGenerator.generateId();
        String sku = hasText(overrideVariant.sku())
                ? overrideVariant.sku()
                : generateSku(productName, variations);

        return ProductVariant.create(
                variantId,
                sku,
                overrideVariant.barcode(),
                variations,
                Boolean.TRUE.equals(overrideVariant.manageInventory())
        );
    }

    private Map<String, MatrixCombinationSynchronizer.VariantCombinationResult> getOverrideVariantMapByMatrixKey(
            List<MatrixCombinationSynchronizer.VariantCombinationResult> variants) {
        if (variants == null) {
            return Map.of();
        }

        return variants.stream()
                .collect(Collectors.toMap(
                        result-> matrixKeyGenerator.generateKey(result.variantCombination().variations()),
                        Function.identity()));
    }

    private List<VariantTypeSelection> getVariantTypeSelectionList(List<UpdateProductCommand.Variant> variants) {
        if (variants == null || variants.isEmpty()) {
            return List.of();
        }
        return variants.stream()
                .flatMap(variant -> variant.variations().stream())
                .collect(Collectors.groupingBy(
                        UpdateProductCommand.Variation::typeId,
                        Collectors.mapping(
                                variation -> new VariantOptionSelection(
                                        variation.optionId(),
                                        variation.typeId()),
                                Collectors.toList()
                        )
                ))
                .entrySet().stream()
                .map(entry -> new VariantTypeSelection(entry.getKey(), entry.getValue()))
                .toList();
    }

    private boolean isStandaloneFullSync(UpdateProductCommand.VariantSync variantSync) {
        return hasOnlyStandaloneTypes(variantSync.variantTypes())
                && variantSync.overrides().stream().allMatch(this::isStandaloneOverride);
    }

    private boolean hasOnlyStandaloneTypes(List<UpdateProductCommand.VariantType> variantTypes) {
        if (variantTypes == null || variantTypes.isEmpty()) {
            return true;
        }
        return variantTypes.stream().allMatch(type ->
                type.typeId() != null
                        && StandaloneVariationFactory.isStandAloneVariation(type.typeId().getValue()));
    }

    private boolean isStandaloneOverride(UpdateProductCommand.Variant override) {
        if (override.variations() == null || override.variations().isEmpty()) {
            return true;
        }
        return override.variations().stream().allMatch(this::isStandaloneCommandVariation);
    }

    private boolean isStandaloneCommandVariation(UpdateProductCommand.Variation variation) {
        if (variation == null || variation.typeId() == null || variation.optionId() == null) {
            return false;
        }
        return StandaloneVariationFactory.isStandAloneVariation(variation.typeId().getValue())
                && StandaloneVariationFactory.isStandAloneVariation(variation.optionId().getValue());
    }

    private ProductVariant resolveStandaloneVariant(Product product, UpdateProductCommand command) {
        Optional<ProductVariant> existingStandalone = findExistingStandaloneVariant(product);
        if (existingStandalone.isPresent()) {
            ProductVariant existing = existingStandalone.get();
            UpdateProductCommand.Variant override = firstOverride(command);
            String sku = override != null && hasText(override.sku())
                    ? override.sku()
                    : existing.getSku();
            String nextBarcode = override != null && override.barcode() != null
                    ? override.barcode()
                    : existing.getBarcode();
            return new ProductVariant(
                    existing.getId(),
                    sku,
                    nextBarcode,
                    ProductVariantStatus.ACTIVE,
                    new ArrayList<>(existing.getVariations()),
                    Boolean.TRUE.equals(override == null ? null : override.manageInventory()),
                    existing.getMediaIds(),
                    existing.getThumbnailMediaId(),
                    existing.getVersion()
            );
        }
        return createStandaloneVariant(command);
    }

    private Optional<ProductVariant> findExistingStandaloneVariant(Product product) {
        return product.getVariants().stream()
                .filter(this::isStandaloneProductVariant)
                .findFirst();
    }

    private boolean isStandaloneProductVariant(ProductVariant variant) {
        return variant.getVariations() != null
                && !variant.getVariations().isEmpty()
                && variant.getVariations().stream().allMatch(StandaloneVariationFactory::isStandAloneVariation);
    }

    private UpdateProductCommand.Variant firstOverride(UpdateProductCommand command) {
        if (command.variantSync() == null || command.variantSync().overrides() == null) {
            return null;
        }
        return command.variantSync().overrides().stream().findFirst().orElse(null);
    }

    private ProductVariant createStandaloneVariant(UpdateProductCommand command) {
        UpdateProductCommand.Variant variant = firstOverride(command);
        List<ProductVariation> variations = StandaloneVariationFactory.create(idGenerator);
        String sku = variant != null
                && hasText(variant.sku())
                ? variant.sku()
                : generateSku(command.name(), variations);

        String barcode = variant == null ? null : variant.barcode();
        return ProductVariant.create(
                idGenerator.generateId(),
                sku,
                barcode,
                variations,
                Boolean.TRUE.equals(variant == null ? null : variant.manageInventory())
        );
    }

    private String generateSku(String productName, List<ProductVariation> variations) {
        return skuGenerator.generate(new SkuGenerator.Context(productName, variations));
    }

    private List<String> syncProductVariants(
            Product product,
            List<ProductVariant> targetVariants,
            boolean deferVariantDeletion
    ) {
        Set<Id> claimedExistingIds = new LinkedHashSet<>();
        Map<Integer, ProductVariant> matchedByVariation = new LinkedHashMap<>();
        for (int i = 0; i < targetVariants.size(); i++) {
            ProductVariant targetVariant = targetVariants.get(i);
            Optional<ProductVariant> existing = product.findVariantByVariation(targetVariant.getVariations());
            if (existing.isPresent()) {
                ProductVariant matched = existing.get();
                claimedExistingIds.add(matched.getId());
                matchedByVariation.put(i, matched);
            }
        }

        Map<Integer, ProductVariant> matchedBySku = new LinkedHashMap<>();
        for (int i = 0; i < targetVariants.size(); i++) {
            if (matchedByVariation.containsKey(i)) {
                continue;
            }
            ProductVariant targetVariant = targetVariants.get(i);
            Optional<ProductVariant> unclaimedSkuMatch = findUnclaimedVariantBySku(
                    product,
                    targetVariant.getSku(),
                    claimedExistingIds
            );
            if (unclaimedSkuMatch.isPresent()) {
                ProductVariant matched = unclaimedSkuMatch.get();
                claimedExistingIds.add(matched.getId());
                matchedBySku.put(i, matched);
            }
        }

        Set<Id> targetVariantIds = applySyncedVariants(
                product,
                targetVariants,
                matchedByVariation,
                matchedBySku
        );

        List<Id> removedVariantIds = product.getVariants().stream()
                .map(ProductVariant::getId)
                .filter(existingId -> !targetVariantIds.contains(existingId))
                .toList();

        if (removedVariantIds.isEmpty()) {
            return List.of();
        }
        if (deferVariantDeletion) {
            List<Id> markedIds = product.markVariantsDeletedSilently(removedVariantIds);
            return markedIds.stream().map(Id::getValue).toList();
        }
        for (Id existingVariantId : removedVariantIds) {
            product.removeVariant(existingVariantId);
        }
        return List.of();
    }

    private Optional<ProductVariant> findUnclaimedVariantBySku(
            Product product,
            String sku,
            Set<Id> claimedExistingIds
    ) {
        if (!hasText(sku)) {
            return Optional.empty();
        }
        return product.getVariants().stream()
                .filter(existing -> !claimedExistingIds.contains(existing.getId()))
                .filter(existing -> existing.getSku() != null && existing.getSku().equalsIgnoreCase(sku))
                .findFirst();
    }

    private Set<Id> applySyncedVariants(
            Product product,
            List<ProductVariant> targetVariants,
            Map<Integer, ProductVariant> matchedByVariation,
            Map<Integer, ProductVariant> matchedBySku
    ) {
        Set<Id> finalTargetVariantIds = new LinkedHashSet<>();
        for (int i = 0; i < targetVariants.size(); i++) {
            ProductVariant targetVariant = targetVariants.get(i);
            if (matchedByVariation.containsKey(i)) {
                ProductVariant existing = matchedByVariation.get(i);
                validateCrossProductSkuAvailability(product.getMerchantId(), targetVariant.getSku(), existing.getId().getValue());
                updateVariant(product, existing, targetVariant);
                finalTargetVariantIds.add(existing.getId());
            } else if (matchedBySku.containsKey(i)) {
                ProductVariant existing = matchedBySku.get(i);
                validateCrossProductSkuAvailability(product.getMerchantId(), targetVariant.getSku(), existing.getId().getValue());
                ProductVariant syncedVariant = new ProductVariant(
                        existing.getId(),
                        targetVariant.getSku(),
                        targetVariant.getBarcode(),
                        ProductVariantStatus.ACTIVE,
                        new ArrayList<>(targetVariant.getVariations()),
                        targetVariant.isManageInventory(),
                        existing.getMediaIds(),
                        existing.getThumbnailMediaId(),
                        existing.getVersion()
                );
                updateVariant(product, existing, syncedVariant);
                finalTargetVariantIds.add(existing.getId());
            } else {
                validateCrossProductSkuAvailability(product.getMerchantId(), targetVariant.getSku(), null);
                product.addVariant(targetVariant);
                finalTargetVariantIds.add(targetVariant.getId());
            }
        }
        return finalTargetVariantIds;
    }

    private void validateCrossProductSkuAvailability(Id merchantId, String sku, String excludeVariantUuid) {
        if (productRepository.isSkuTaken(merchantId, sku, excludeVariantUuid)) {
            throw new CatalogServiceException(
                    new CatalogServiceError.SkuAlreadyExists(sku)
            );
        }
    }

    private void updateVariant(Product product, ProductVariant existing, ProductVariant target) {
        boolean updated = product.updateVariant(existing, target);
        if (!updated) {
            throw new CatalogServiceException(
                    new CatalogServiceError.VariantUpdateFailed(target.getId().getValue())
            );
        }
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

    private List<VariantTypeSelection> mapVariantTypeSelectionList(List<UpdateProductCommand.VariantType> variantTypes) {
        if (variantTypes == null || variantTypes.isEmpty()) {
            return List.of();
        }
        return variantTypes.stream()
                .map(variantType -> new VariantTypeSelection(
                        variantType.typeId(),
                        variantType.options().stream()
                                .map(option -> new VariantOptionSelection(
                                        option.optionId(),
                                        variantType.typeId()))
                                .toList()
                ))
                .toList();
    }

    private List<GetProductPayload.Description> mapPayloadDescriptions(List<Description> descriptions) {
        return descriptions.stream()
                .map(d -> new GetProductPayload.Description(
                        d.getId() == null ? null : new CommonId(d.getId().getValue()),
                        d.getName(),
                        d.getTitle(),
                        d.getDescription()
                ))
                .toList();
    }

    private List<GetProductPayload.Media> mapPayloadMedias(List<ProductMedia> medias) {
        return medias.stream()
                .map(media -> new GetProductPayload.Media(
                        media.getId() == null ? null : new CommonId(media.getId().getValue()),
                        media.getStorageKey(),
                        media.getUrl(),
                        media.getContentType(),
                        media.getRank()
                ))
                .toList();
    }

    private String resolveSlug(UpdateProductCommand command, Product product) {
        boolean slugProvided = command.slug() != null && !command.slug().isBlank();
        if (!slugProvided) {
            return product.getSlug();
        }
        String name = hasText(command.name()) ? command.name() : product.getName();
        return uniqueSlugResolver.resolve(command.merchantId(), command.slug(), name, product.getId().getValue());
    }

    private static ProductBeforeSnapshot captureBeforeSnapshot(Product product) {
        List<ProductBeforeSnapshot.DescriptionSnapshot> descriptions = product.getDescriptions().stream()
                .map(d -> new ProductBeforeSnapshot.DescriptionSnapshot(
                        d.getId() == null ? null : d.getId().getValue(),
                        d.getName(),
                        d.getTitle(),
                        d.getDescription()
                ))
                .toList();
        List<ProductBeforeSnapshot.MediaSnapshot> medias = product.getMedias().stream()
                .map(m -> new ProductBeforeSnapshot.MediaSnapshot(
                        m.getId() == null ? null : m.getId().getValue(),
                        m.getStorageKey(),
                        m.getUrl(),
                        m.getContentType(),
                        m.getRank()
                ))
                .toList();
        List<ProductBeforeSnapshot.VariantSnapshot> variants = product.getVariants().stream()
                .map(v -> new ProductBeforeSnapshot.VariantSnapshot(
                        v.getId().getValue(),
                        v.getSku(),
                        v.getBarcode(),
                        v.getStatus() == null ? null : v.getStatus().name(),
                        v.isManageInventory(),
                        v.getVariations().stream()
                                .map(variation -> new ProductBeforeSnapshot.VariationSnapshot(
                                        variation.getTypeId().getValue(),
                                        variation.getOptionId().getValue()
                                ))
                                .toList(),
                        v.getMediaIds().stream().map(Id::getValue).toList(),
                        v.getThumbnailMediaId() == null ? null : v.getThumbnailMediaId().getValue()
                ))
                .toList();
        return new ProductBeforeSnapshot(
                product.getName(),
                product.getCategoryId() == null ? null : product.getCategoryId().getValue(),
                product.getListingCondition() == null ? null : product.getListingCondition().name(),
                product.getConditionNote(),
                product.getStatus() == null ? null : product.getStatus().name(),
                product.getSlug(),
                descriptions,
                medias,
                variants
        );
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
