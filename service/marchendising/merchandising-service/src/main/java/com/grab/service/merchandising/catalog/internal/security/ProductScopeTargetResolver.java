package com.grab.service.merchandising.catalog.internal.security;

import com.catalog.application.model.read.ProductView;
import com.catalog.application.port.outbound.ProductQueryPort;
import com.grab.security.core.scope.ScopeBinding;
import com.grab.security.core.scope.ScopeTargetResolution;
import com.grab.security.core.scope.ScopeTargetResolver;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
public class ProductScopeTargetResolver implements ScopeTargetResolver {

    public static final String RESOURCE_TYPE = "catalog.product";

    private final ProductQueryPort productQueryPort;

    public ProductScopeTargetResolver(ProductQueryPort productQueryPort) {
        this.productQueryPort = Objects.requireNonNull(productQueryPort, "productQueryPort is required");
    }

    @Override
    public String resourceType() {
        return RESOURCE_TYPE;
    }

    @Override
    public ScopeTargetResolution resolve(String resourceId) {
        if (resourceId == null || resourceId.isBlank()) {
            return new ScopeTargetResolution.Unresolvable("Product id must not be blank");
        }
        Optional<ProductView> found = productQueryPort.findById(resourceId);
        if (found.isEmpty()) {
            return new ScopeTargetResolution.NotFound();
        }
        ProductView product = found.get();
        String merchantId = product.merchantId();
        if (merchantId == null || merchantId.isBlank()) {
            return new ScopeTargetResolution.Unresolvable("Product merchantId is missing");
        }
        ScopeBinding merchantBinding = new ScopeBinding(MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId);
        return ScopeTargetResolution.Owned.of(merchantBinding);
    }
}
