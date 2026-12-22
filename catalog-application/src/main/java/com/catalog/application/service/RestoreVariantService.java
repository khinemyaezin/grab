package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.write.RestoreVariantCommand;
import com.catalog.application.port.inbound.RestoreVariantUseCase;
import com.catalog.domain.aggregate.Product;
import com.catalog.domain.aggregate.ProductVariant;
import com.catalog.domain.port.outbound.ProductRepository;
import com.catalog.domain.valueobject.ProductVariantStatus;
import com.grab.framework.id.Id;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;

import java.util.Objects;

public class RestoreVariantService implements RestoreVariantUseCase {

    private static final Logger log = Loggers.getLogger(RestoreVariantService.class);

    private final ProductRepository productRepository;

    public RestoreVariantService(ProductRepository productRepository) {
        this.productRepository = Objects.requireNonNull(productRepository, "productRepository");
    }

    @Override
    public void execute(RestoreVariantCommand command) {
        Id productId = command.productId();
        Id merchantId = command.merchantId();
        Id variantId = command.variantId();
        Product product = productRepository.find(productId, merchantId)
                .orElseThrow(() -> new CatalogServiceException(
                        new CatalogServiceError.ProductNotFound(productId.getValue())
                ));

        ProductVariant existing = product.findVariantById(variantId)
                .orElseThrow(() -> new CatalogServiceException(
                        new CatalogServiceError.VariantNotFound(variantId.getValue())
                ));

        String currentSku = existing.getSku();
        String currentBarcode = existing.getBarcode();
        String previousSku = command.previousSku();
        String previousBarcode = command.previousBarcode();
        boolean previousManageInventory = command.previousManageInventory();
        boolean barcodeMatches = Objects.equals(currentBarcode, previousBarcode);
        boolean alreadyRestored = currentSku.equalsIgnoreCase(previousSku)
                && barcodeMatches
                && existing.isManageInventory() == previousManageInventory;
        if (alreadyRestored) {
            return;
        }

        String expectedCurrentSku = command.expectedCurrentSku();
        if (expectedCurrentSku != null && !currentSku.equalsIgnoreCase(expectedCurrentSku)) {
            throw new CatalogServiceException(
                    new CatalogServiceError.VariantUpdateFailed(variantId.getValue()),
                    "Variant SKU changed concurrently before compensation"
            );
        }

        if (!currentSku.equalsIgnoreCase(previousSku)) {
            boolean skuTaken = productRepository.isSkuTaken(merchantId, previousSku, variantId.getValue());
            if (skuTaken) {
                throw new CatalogServiceException(new CatalogServiceError.SkuAlreadyExists(previousSku));
            }
        }

        ProductVariantStatus status = existing.isActive()
                ? ProductVariantStatus.ACTIVE
                : ProductVariantStatus.DELETED;
        ProductVariant restored = new ProductVariant(
                existing.getId(),
                previousSku,
                previousBarcode,
                status,
                existing.getVariations().stream().toList(),
                previousManageInventory,
                existing.getMediaIds(),
                existing.getThumbnailMediaId(),
                existing.getVersion()
        );

        boolean ok = product.updateVariant(existing, restored);
        if (!ok) {
            throw new CatalogServiceException(
                    new CatalogServiceError.VariantUpdateFailed(variantId.getValue()),
                    "Failed to restore variant"
            );
        }

        log.info("Restoring variant productId={} variantId={} previousSku={}", productId.getValue(), variantId.getValue(), previousSku);
        productRepository.save(product);
    }
}
