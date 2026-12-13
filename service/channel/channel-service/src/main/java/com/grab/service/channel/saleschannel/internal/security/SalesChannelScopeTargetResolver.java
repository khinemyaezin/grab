package com.grab.service.channel.saleschannel.internal.security;

import com.grab.security.core.scope.ScopeBinding;
import com.grab.security.core.scope.ScopeTargetResolution;
import com.grab.security.core.scope.ScopeTargetResolver;
import com.merchant.application.security.MerchantScopeManifest;
import com.saleschannel.application.model.read.SalesChannelView;
import com.saleschannel.application.port.outbound.SalesChannelQueryPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
public class SalesChannelScopeTargetResolver implements ScopeTargetResolver {

    public static final String RESOURCE_TYPE = "saleschannel.channel";

    private final SalesChannelQueryPort salesChannelQueryPort;

    public SalesChannelScopeTargetResolver(SalesChannelQueryPort salesChannelQueryPort) {
        this.salesChannelQueryPort = Objects.requireNonNull(salesChannelQueryPort, "salesChannelQueryPort is required");
    }

    @Override
    public String resourceType() {
        return RESOURCE_TYPE;
    }

    @Override
    public ScopeTargetResolution resolve(String resourceId) {
        if (resourceId == null || resourceId.isBlank()) {
            return new ScopeTargetResolution.Unresolvable("SalesChannel id must not be blank");
        }
        Optional<SalesChannelView> found = salesChannelQueryPort.findById(resourceId);
        if (found.isEmpty()) {
            return new ScopeTargetResolution.NotFound();
        }
        SalesChannelView view = found.get();
        String merchantId = view.merchantId();
        if (merchantId == null || merchantId.isBlank()) {
            return new ScopeTargetResolution.Unresolvable("SalesChannel merchantId is missing");
        }
        ScopeBinding merchantBinding = new ScopeBinding(MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId);
        return ScopeTargetResolution.Owned.of(merchantBinding);
    }
}
