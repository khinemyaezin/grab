package com.catalog.application.service;

import com.catalog.application.port.inbound.UpdateVariantUseCase;

import com.catalog.domain.aggregate.Product;
import com.catalog.domain.aggregate.ProductVariant;
import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.port.outbound.ProductRepository;
import com.catalog.domain.valueobject.ProductVariantStatus;
import com.catalog.domain.valueobject.Sku;
import com.grab.framework.id.Id;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.catalog.application.model.write.UpdateVariantCommand;
import com.catalog.application.model.write.UpdateVariantResult;
import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;

import java.util.Optional;

@lombok.RequiredArgsConstructor
public class UpdateVariantService implements UpdateVariantUseCase {

    private static final Logger log = Loggers.getLogger(UpdateVariantService.class);

    private final ProductRepository productRepository;

    public UpdateVariantResult execute(UpdateVariantCommand command) {
        log.debug("Handling UpdateVariantCommand for productId={} sku={}", command.productId(), command.variantId());

        Optional<Product> hasProduct = productRepository.find(command.productId(), command.merchantId());
        if (hasProduct.isEmpty()) {
            throw new CatalogServiceException(
                    new CatalogServiceError.ProductNotFound(command.productId().getValue())
            );
        }

        Product product = hasProduct.get();
        if (command.expectedProductVersion() != null && command.expectedProductVersion() != product.getVersion()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.ConcurrentModification("Product", product.getId().getValue()),
                    "Product was modified concurrently."
            );
        }

        ProductVariant existing = product.findVariantById(command.variantId())
                .orElseThrow(() -> new CatalogServiceException(
                        new CatalogServiceError.VariantNotFound(command.variantId().getValue())
                ));

        if (command.expectedVariantVersion() != null && command.expectedVariantVersion() != existing.getVersion()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.ConcurrentModification("ProductVariant", existing.getId().getValue()),
                    "Product variant was modified concurrently."
            );
        }

        if (existing.isDeleted()) {
            throw new CatalogServiceException(
                    new CatalogServiceError.VariantDeletedCannotUpdate(command.variantId().getValue())
            );
        }

        String previousSku = existing.getSku();
        String previousBarcode = existing.getBarcode();
        boolean previousManageInventory = existing.isManageInventory();
        Sku targetSku = Sku.of(command.sku());

        if (!existing.getSkuValue().sameAs(targetSku)) {
            validateSkuAvailability(command.merchantId(), targetSku.value(), command.variantId().getValue());
        }

        Boolean requestedManageInventory = command.manageInventory();
        boolean manageInventory = requestedManageInventory != null
                ? requestedManageInventory
                : previousManageInventory;
        ProductVariantStatus status = existing.isActive()
                ? ProductVariantStatus.ACTIVE
                : ProductVariantStatus.DELETED;
        String nextBarcode = command.barcode() != null ? command.barcode() : existing.getBarcode();
        ProductVariant updated = new ProductVariant(
                existing.getId(),
                targetSku.value(),
                nextBarcode,
                status,
                existing.getVariations().stream().toList(),
                manageInventory,
                existing.getMediaIds(),
                existing.getThumbnailMediaId(),
                existing.getVersion()
        );

        boolean ok = product.updateVariant(existing, updated);
        if (!ok) {
            throw new CatalogServiceException(
                    new CatalogServiceError.VariantUpdateFailed(command.variantId().getValue()),
                    "Failed to update variant: uniqueness or index error"
            );
        }

        productRepository.save(product);

        return new UpdateVariantResult(
                product.getId().getValue(),
                updated.getId().getValue(),
                updated.getSku(),
                updated.getBarcode(),
                updated.isActive() ? ProductVariantStatus.ACTIVE.name() : ProductVariantStatus.DELETED.name(),
                previousSku,
                previousBarcode,
                previousManageInventory
        );
    }

    private void validateSkuAvailability(Id merchantId, String sku, String excludeVariantUuid) {
        if (productRepository.isSkuTaken(merchantId, sku, excludeVariantUuid)) {
            throw new CatalogServiceException(
                    new CatalogServiceError.SkuAlreadyExists(sku)
            );
        }
    }
}
