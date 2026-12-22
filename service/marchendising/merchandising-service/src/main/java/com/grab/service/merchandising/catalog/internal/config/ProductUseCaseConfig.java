package com.grab.service.merchandising.catalog.internal.config;

import com.catalog.application.port.inbound.*;
import com.catalog.application.port.outbound.*;
import com.catalog.application.service.ProductMediaConverter;
import com.catalog.application.service.*;
import com.catalog.domain.port.outbound.*;
import com.catalog.domain.service.*;
import com.catalog.domain.service.impl.*;
import com.catalog.domain.valueobject.ProductVariation;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.storage.FileStoragePort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Comparator;

@Configuration(proxyBeanMethods = false)
public class ProductUseCaseConfig {

    @Bean
    public SkuGenerator skuGenerator() {
        return new DefaultSkuGenerator();
    }

    @Bean
    public MatrixCombinationService variantCombination() {
        return new DefaultMatrixCombinationService();
    }

    @Bean
    public VariantDeletionStrategy variantDeletionStrategy() {
        return new FullOptionHardDeleteStrategy();
    }

    @Bean
    public Comparator<ProductVariation> getVariationComparator() {
        return new ProductVariationComparator();
    }

    @Bean
    public MatrixKeyGenerator variationKeyGenerator(Comparator<ProductVariation> getVariationComparator) {
        return new DefaultMatrixKeyGenerator(getVariationComparator);
    }

    @Bean
    public VariationMatrixMatcher variationMatrixMatcher(MatrixKeyGenerator matrixKeyGenerator) {
        return new DefaultVariationMatrixMatcher(matrixKeyGenerator);
    }

    @Bean
    public MatrixCombinationSynchronizer variantCombinationManager(
            MatrixKeyGenerator matrixKeyGenerator,
            VariationMatrixMatcher variationMatrixMatcher) {
        return new DefaultMatrixCombinationSynchronizer(matrixKeyGenerator, variationMatrixMatcher);
    }

    @Bean
    public ProductMediaService productMediaService() {
        return new DefaultProductMediaService();
    }

    @Bean
    public UniqueSlugResolver uniqueSlugResolver(ProductRepository productRepository) {
        return new UniqueSlugResolver(productRepository);
    }

    @Bean
    public MediaUploadValidator mediaUploadValidator(
            @Value("${storage.upload.max-size-bytes:10485760}") long maxSizeBytes) {
        return new MediaUploadValidator(maxSizeBytes);
    }

    @Bean
    public ProductMediaConverter productMediaQueryMapper(FileStoragePort fileStoragePort) {
        return new ProductMediaConverter(fileStoragePort);
    }

    @Bean
    public ApplyProductStatusUseCase applyProductStatusUseCase(ProductRepository productRepository) {
        return new ApplyProductStatusService(productRepository);
    }

    @Bean
    public CheckProductPublishableUseCase checkProductPublishableUseCase(ProductQueryPort productQueryPort) {
        return new CheckProductPublishableService(productQueryPort);
    }

    @Bean
    public CreateProductMediaUploadUseCase createProductMediaUploadUseCase(ProductRepository productRepository, FileStoragePort fileStoragePort, IdGenerator idGenerator, MediaUploadValidator mediaUploadValidator) {
        return new CreateProductMediaUploadService(productRepository, fileStoragePort, idGenerator, mediaUploadValidator);
    }

    @Bean
    public CategoryEligibilityValidator categoryEligibilityValidator(
            SellerListingCapabilityPort sellerListingCapabilityPort
    ) {
        return new CategoryEligibilityValidator(sellerListingCapabilityPort);
    }

    @Bean
    public CreateProductSetUseCase createProductSetUseCase(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            UniqueSlugResolver uniqueSlugResolver,
            IdGenerator idGenerator,
            SkuGenerator skuGenerator,
            MatrixCombinationService matrixCombinationService,
            MatrixKeyGenerator matrixKeyGenerator,
            CategoryEligibilityValidator categoryEligibilityValidator
    ) {
        return new CreateProductSetService(
                productRepository,
                categoryRepository,
                uniqueSlugResolver,
                idGenerator,
                skuGenerator,
                matrixCombinationService,
                matrixKeyGenerator,
                categoryEligibilityValidator
        );
    }

    @Bean
    public CreateStagedMediaUploadUseCase createStagedMediaUploadUseCase(FileStoragePort fileStoragePort, IdGenerator idGenerator, MediaUploadValidator mediaUploadValidator) {
        return new CreateStagedMediaUploadService(fileStoragePort, idGenerator, mediaUploadValidator);
    }

    @Bean
    public DeleteCategoryUseCase deleteCategoryUseCase(CategoryRepository categoryRepository, CategoryHierarchyQueryPort categoryHierarchyQueryPort, CategoryHierarchyRepository categoryHierarchyRepository, ProductRepository productRepository) {
        return new DeleteCategoryService(categoryRepository, categoryHierarchyQueryPort, categoryHierarchyRepository, productRepository);
    }

    @Bean
    public DeleteProductUseCase deleteProductUseCase(ProductRepository productRepository) {
        return new DeleteProductService(productRepository);
    }

    @Bean
    public DeleteVariantUseCase deleteVariantUseCase(ProductRepository productRepository) {
        return new DeleteVariantService(productRepository);
    }

    @Bean
    public GetCategoryChildrenUseCase getCategoryChildrenUseCase(CategoryQueryPort categoryQueryRepository) {
        return new GetCategoryChildrenService(categoryQueryRepository);
    }

    @Bean
    public GetCategoryLeafNodesByNameUseCase getCategoryLeafNodesByNameUseCase(CategoryQueryPort categoryQueryRepository) {
        return new GetCategoryLeafNodesByNameService(categoryQueryRepository);
    }

    @Bean
    public GetCategoryParentUseCase getCategoryParentUseCase(CategoryQueryPort categoryQueryRepository) {
        return new GetCategoryParentService(categoryQueryRepository);
    }

    @Bean
    public GetCategoryUseCase getCategoryUseCase(CategoryQueryPort categoryQueryRepository) {
        return new GetCategoryService(categoryQueryRepository);
    }

    @Bean
    public GetCategoryTreeUseCase getCategoryTreeUseCase(CategoryQueryPort categoryQueryRepository) {
        return new GetCategoryTreeService(categoryQueryRepository);
    }

    @Bean
    public GetProductAuditUseCase getProductAuditUseCase(ProductAuditQueryPort productAuditQueryPort, ProductQueryPort productQueryPort) {
        return new GetProductAuditService(productAuditQueryPort, productQueryPort);
    }

    @Bean
    public GetProductBySlugUseCase getProductBySlugUseCase(ProductQueryPort productQueryPort, VariantOptionQueryPort variantOptionQueryRepository, MerchantAvailabilityQueryPort merchantAvailabilityQueryPort, IdGenerator idGenerator, ProductMediaConverter productMediaConverter) {
        return new GetProductBySlugService(productQueryPort, variantOptionQueryRepository, merchantAvailabilityQueryPort, productMediaConverter, idGenerator);
    }

    @Bean
    public GetProductUseCase getProductUseCase(ProductQueryPort productQueryRepository, VariantOptionQueryPort variantOptionQueryRepository, IdGenerator idGenerator, CategoryQueryPort categoryQueryRepository, MatrixKeyGenerator matrixKeyGenerator, ProductMediaConverter productMediaConverter) {
        return new GetProductService(productQueryRepository, variantOptionQueryRepository, idGenerator, categoryQueryRepository, matrixKeyGenerator, productMediaConverter);
    }

    @Bean
    public GetVariantOptionsByNameUseCase getVariantOptionsByNameUseCase(VariantOptionQueryPort variantOptionQueryRepository) {
        return new GetVariantOptionsByNameService(variantOptionQueryRepository);
    }

    @Bean
    public GetVariantUseCase getVariantUseCase(ProductQueryPort productQueryPort, VariantOptionQueryPort variantOptionQueryRepository, IdGenerator idGenerator, MatrixKeyGenerator matrixKeyGenerator) {
        return new GetVariantService(productQueryPort, variantOptionQueryRepository, idGenerator, matrixKeyGenerator);
    }

    @Bean
    public GetVariantTypesByNameUseCase getVariantTypesByNameUseCase(VariantTypeQueryPort variantTypeQueryRepository) {
        return new GetVariantTypesByNameService(variantTypeQueryRepository);
    }

    @Bean
    public ListProductPublicationsUseCase listProductPublicationsUseCase(ProductQueryPort productQueryRepository) {
        return new ListProductPublicationsService(productQueryRepository);
    }

    @Bean
    public ModerateProductUseCase moderateProductUseCase(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            CategoryEligibilityValidator categoryEligibilityValidator
    ) {
        return new ModerateProductService(productRepository, categoryRepository, categoryEligibilityValidator);
    }

    @Bean
    public ProductSearchUseCase productSearchUseCase(ProductQueryPort productQueryRepository, CategoryQueryPort categoryRepository, FileStoragePort fileStoragePort) {
        return new ProductSearchService(productQueryRepository, categoryRepository, fileStoragePort);
    }

    @Bean
    public ProductVariantSearchUseCase productVariantSearchUseCase(ProductVariantQueryPort productVariantQueryRepository, CategoryQueryPort categoryRepository) {
        return new ProductVariantSearchService(productVariantQueryRepository, categoryRepository);
    }

    @Bean
    public PublishProductToChannelUseCase publishProductToChannelUseCase(ProductRepository productRepository, ProductPublicationRepository productPublicationRepository) {
        return new PublishProductToChannelService(productRepository, productPublicationRepository);
    }

    @Bean
    public ReplaceProductDescriptionsUseCase replaceProductDescriptionsUseCase(ProductRepository productRepository, IdGenerator idGenerator) {
        return new ReplaceProductDescriptionsService(productRepository, idGenerator);
    }

    @Bean
    public ReplaceProductMediaUseCase replaceProductMediaUseCase(ProductRepository productRepository, FileStoragePort fileStoragePort, IdGenerator idGenerator, ProductMediaService productMediaService) {
        return new ReplaceProductMediaService(productRepository, fileStoragePort, idGenerator, productMediaService);
    }

    @Bean
    public RestoreVariantUseCase restoreVariantUseCase(ProductRepository productRepository) {
        return new RestoreVariantService(productRepository);
    }

    @Bean
    public SaveCategoryUseCase saveCategoryUseCase(CategoryRepository categoryRepository, IdGenerator idGenerator) {
        return new SaveCategoryService(categoryRepository, idGenerator);
    }

    @Bean
    public SetVariantMediaUseCase setVariantMediaUseCase(ProductRepository productRepository, ProductMediaService productMediaService) {
        return new SetVariantMediaService(productRepository, productMediaService);
    }

    @Bean
    public UnpublishProductFromChannelUseCase unpublishProductFromChannelUseCase(ProductRepository productRepository, ProductPublicationRepository productPublicationRepository) {
        return new UnpublishProductFromChannelService(productRepository, productPublicationRepository);
    }

    @Bean
    public UpdateProductUseCase updateProductUseCase(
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
        return new UpdateProductService(
                productRepository,
                categoryRepository,
                uniqueSlugResolver,
                idGenerator,
                skuGenerator,
                matrixCombinationService,
                matrixCombinationSynchronizer,
                matrixKeyGenerator,
                categoryEligibilityValidator
        );
    }

    @Bean
    public UpdateProductStatusUseCase updateProductStatusUseCase(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            CategoryEligibilityValidator categoryEligibilityValidator
    ) {
        return new UpdateProductStatusService(productRepository, categoryRepository, categoryEligibilityValidator);
    }

    @Bean
    public UpdateVariantUseCase updateVariantUseCase(ProductRepository productRepository) {
        return new UpdateVariantService(productRepository);
    }

    @Bean
    public UpsertMerchantAvailabilityUseCase upsertMerchantAvailabilityUseCase(MerchantAvailabilityRepository merchantAvailabilityRepository) {
        return new UpsertMerchantAvailabilityService(merchantAvailabilityRepository);
    }

    @Bean
    public VariationMatrixUseCase variationMatrixUseCase(MatrixCombinationService matrixCombinationService, MatrixKeyGenerator matrixKeyGenerator, IdGenerator idGenerator, VariationMatrixMatcher matcher) {
        return new VariationMatrixService(matrixCombinationService, matrixKeyGenerator, idGenerator, matcher);
    }

    @Bean
    public FindPublishedVariantUseCase findPublishedVariantUseCase(BuyabilityQueryPort buyabilityQueryPort) {
        return new FindPublishedVariantService(buyabilityQueryPort);
    }

    @Bean
    public FindCatalogVariantSliceUseCase findCatalogVariantSliceUseCase(BuyabilityQueryPort buyabilityQueryPort) {
        return new FindCatalogVariantSliceService(buyabilityQueryPort);
    }

    @Bean
    public ListCatalogPublicationsUseCase listCatalogPublicationsUseCase(BuyabilityQueryPort buyabilityQueryPort) {
        return new ListCatalogPublicationsService(buyabilityQueryPort);
    }

    @Bean
    public ListPublishedProductChannelsAfterUseCase listPublishedProductChannelsAfterUseCase(
            PublishedProductChannelQueryPort publishedProductChannelQueryPort
    ) {
        return new ListPublishedProductChannelsAfterService(publishedProductChannelQueryPort);
    }

    @Bean
    public ListPublishedProductChannelsBySkuUseCase listPublishedProductChannelsBySkuUseCase(
            PublishedProductChannelQueryPort publishedProductChannelQueryPort
    ) {
        return new ListPublishedProductChannelsBySkuService(publishedProductChannelQueryPort);
    }

    @Bean
    public ListPublishedProductChannelsForSalesChannelAfterUseCase listPublishedProductChannelsForSalesChannelAfterUseCase(
            PublishedProductChannelQueryPort publishedProductChannelQueryPort
    ) {
        return new ListPublishedProductChannelsForSalesChannelAfterService(publishedProductChannelQueryPort);
    }

    @Bean
    public ListVariantIdsForProductUseCase listVariantIdsForProductUseCase(BuyabilityQueryPort buyabilityQueryPort) {
        return new ListVariantIdsForProductService(buyabilityQueryPort);
    }

    @Bean
    public ListSalesChannelIdsForVariantUseCase listSalesChannelIdsForVariantUseCase(BuyabilityQueryPort buyabilityQueryPort) {
        return new ListSalesChannelIdsForVariantService(buyabilityQueryPort);
    }

    @Bean
    public ProductDetailResultAssembler productDetailResultAssembler(
            VariantOptionQueryPort variantOptionQueryPort,
            IdGenerator idGenerator,
            CategoryQueryPort categoryQueryPort,
            MatrixKeyGenerator matrixKeyGenerator,
            ProductMediaConverter productMediaConverter
    ) {
        return new ProductDetailResultAssembler(
                variantOptionQueryPort,
                idGenerator,
                categoryQueryPort,
                matrixKeyGenerator,
                productMediaConverter
        );
    }

    @Bean
    public GetCatalogProductFactsUseCase getCatalogProductFactsUseCase(
            BuyabilityQueryPort buyabilityQueryPort,
            ProductQueryPort productQueryPort,
            ProductDetailResultAssembler productDetailResultAssembler
    ) {
        return new GetCatalogProductFactsService(
                buyabilityQueryPort,
                productQueryPort,
                productDetailResultAssembler
        );
    }

    @Bean
    public GetCatalogVariantFactsUseCase getCatalogVariantFactsUseCase(
            BuyabilityQueryPort buyabilityQueryPort,
            ProductQueryPort productQueryPort,
            ProductDetailResultAssembler productDetailResultAssembler
    ) {
        return new GetCatalogVariantFactsService(
                buyabilityQueryPort,
                productQueryPort,
                productDetailResultAssembler
        );
    }

    @Bean
    public CheckProductPublishedToChannelUseCase checkProductPublishedToChannelUseCase(
            BuyabilityQueryPort buyabilityQueryPort
    ) {
        return new CheckProductPublishedToChannelService(buyabilityQueryPort);
    }

    @Bean
    public PublishProductTargetsUseCase publishProductTargetsUseCase(
            PublishProductToChannelUseCase publishProductToChannelUseCase
    ) {
        return new PublishProductTargetsService(publishProductToChannelUseCase);
    }

    @Bean
    public UnpublishProductTargetsUseCase unpublishProductTargetsUseCase(
            UnpublishProductFromChannelUseCase unpublishProductFromChannelUseCase
    ) {
        return new UnpublishProductTargetsService(unpublishProductFromChannelUseCase);
    }

    @Bean
    public AssertProductPublishableUseCase assertProductPublishableUseCase(
            CheckProductPublishableUseCase checkProductPublishableUseCase
    ) {
        return new AssertProductPublishableService(checkProductPublishableUseCase);
    }

    @Bean
    public AssertVariantUpdatableUseCase assertVariantUpdatableUseCase(ProductQueryPort productQueryPort) {
        return new AssertVariantUpdatableService(productQueryPort);
    }

    @Bean
    public AssertProductUpdatableUseCase assertProductUpdatableUseCase(
            ProductQueryPort productQueryPort,
            CategoryQueryPort categoryQueryPort,
            CategoryEligibilityValidator categoryEligibilityValidator
    ) {
        return new AssertProductUpdatableService(productQueryPort, categoryQueryPort, categoryEligibilityValidator);
    }

    @Bean
    public RestoreProductSnapshotUseCase restoreProductSnapshotUseCase(ProductRepository productRepository) {
        return new RestoreProductSnapshotService(productRepository);
    }

    @Bean
    public FinalizeRemovedVariantsUseCase finalizeRemovedVariantsUseCase(ProductRepository productRepository) {
        return new FinalizeRemovedVariantsService(productRepository);
    }
}

