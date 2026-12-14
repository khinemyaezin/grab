package com.grab.service.merchandising.pricing.internal.security;

import com.grab.security.core.scope.ScopeBinding;
import com.grab.security.core.scope.ScopeTargetResolution;
import com.grab.security.core.scope.ScopeTargetResolver;
import com.merchant.application.security.MerchantScopeManifest;
import com.pricing.application.model.read.VariantPriceSetLinkView;
import com.pricing.application.port.outbound.VariantPriceSetLinkQueryPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public class PriceSetScopeTargetResolver implements ScopeTargetResolver {

    public static final String RESOURCE_TYPE = "pricing.price-set";

    private final VariantPriceSetLinkQueryPort variantPriceSetLinkQueryPort;

    public PriceSetScopeTargetResolver(VariantPriceSetLinkQueryPort variantPriceSetLinkQueryPort) {
        this.variantPriceSetLinkQueryPort = Objects.requireNonNull(
                variantPriceSetLinkQueryPort,
                "variantPriceSetLinkQueryPort is required"
        );
    }

    @Override
    public String resourceType() {
        return RESOURCE_TYPE;
    }

    @Override
    public ScopeTargetResolution resolve(String resourceId) {
        if (resourceId == null || resourceId.isBlank()) {
            return new ScopeTargetResolution.Unresolvable("PriceSet id must not be blank");
        }
        List<VariantPriceSetLinkView> links = variantPriceSetLinkQueryPort.findByPriceSetId(resourceId);
        if (links == null || links.isEmpty()) {
            return new ScopeTargetResolution.NotFound();
        }
        String resolvedMerchantId = null;
        for (VariantPriceSetLinkView link : links) {
            String merchantId = link.merchantId();
            if (merchantId == null || merchantId.isBlank()) {
                return new ScopeTargetResolution.Unresolvable("PriceSet merchantId is missing");
            }
            if (resolvedMerchantId == null) {
                resolvedMerchantId = merchantId;
            } else if (!resolvedMerchantId.equals(merchantId)) {
                return new ScopeTargetResolution.Unresolvable("PriceSet has conflicting merchant owners");
            }
        }
        ScopeBinding merchantBinding = new ScopeBinding(MerchantScopeManifest.ACCOUNT_SCOPE_KEY, resolvedMerchantId);
        return ScopeTargetResolution.Owned.of(merchantBinding);
    }
}
