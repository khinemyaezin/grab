package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.read.AssertProductPublishableQuery;
import com.catalog.application.model.read.CheckProductPublishableQuery;
import com.catalog.application.model.read.CheckProductPublishableResult;
import com.catalog.application.port.inbound.AssertProductPublishableUseCase;
import com.catalog.application.port.inbound.CheckProductPublishableUseCase;

import java.util.Objects;

public class AssertProductPublishableService implements AssertProductPublishableUseCase {

    private final CheckProductPublishableUseCase checkProductPublishableUseCase;

    public AssertProductPublishableService(CheckProductPublishableUseCase checkProductPublishableUseCase) {
        this.checkProductPublishableUseCase = Objects.requireNonNull(
                checkProductPublishableUseCase,
                "checkProductPublishableUseCase"
        );
    }

    @Override
    public void execute(AssertProductPublishableQuery query) {
        String productId = query.productId();
        String merchantId = query.merchantId();
        CheckProductPublishableQuery checkQuery = new CheckProductPublishableQuery(productId, merchantId);
        CheckProductPublishableResult result = checkProductPublishableUseCase.execute(checkQuery);
        if (result == null || !result.publishable()) {
            CatalogServiceError.ProductNotPublishable error = new CatalogServiceError.ProductNotPublishable(productId);
            String message = "Product is not eligible for publication: " + productId;
            throw new CatalogServiceException(error, message);
        }
    }
}
