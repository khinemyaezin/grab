package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.write.FinalizeRemovedVariantsCommand;
import com.catalog.application.port.inbound.FinalizeRemovedVariantsUseCase;
import com.catalog.domain.aggregate.Product;
import com.catalog.domain.port.outbound.ProductRepository;
import com.grab.framework.id.Id;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;

import java.util.List;
import java.util.Objects;

public class FinalizeRemovedVariantsService implements FinalizeRemovedVariantsUseCase {

    private static final Logger log = Loggers.getLogger(FinalizeRemovedVariantsService.class);

    private final ProductRepository productRepository;

    public FinalizeRemovedVariantsService(ProductRepository productRepository) {
        this.productRepository = Objects.requireNonNull(productRepository, "productRepository");
    }

    @Override
    public void execute(FinalizeRemovedVariantsCommand command) {
        List<Id> variantIds = command.variantIds();
        if (variantIds == null || variantIds.isEmpty()) {
            return;
        }
        Id productId = command.productId();
        Id merchantId = command.merchantId();
        Product product = productRepository.find(productId, merchantId)
                .orElseThrow(() -> new CatalogServiceException(
                        new CatalogServiceError.ProductNotFound(productId.getValue())
                ));

        boolean removedAny = false;
        for (Id variantId : variantIds) {
            if (product.findVariantById(variantId).isPresent()) {
                product.removeVariant(variantId);
                removedAny = true;
            }
        }
        if (removedAny) {
            log.info("Finalized removed variants productId={} count={}", productId.getValue(), variantIds.size());
            productRepository.save(product);
        }
    }
}
