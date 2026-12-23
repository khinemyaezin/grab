package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import com.catalog.application.security.CatalogAuthorityManifest;
import com.grab.security.core.AccessContext;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Component
public class SellerCatalogCapabilityResolver {

    private static final String C2C_SELLER_TYPE = "C2C_SELLER";

    private final SellerMerchantQueryService merchantQueryService;

    public SellerCatalogCapabilityResolver(SellerMerchantQueryService merchantQueryService) {
        this.merchantQueryService = Objects.requireNonNull(merchantQueryService, "merchantQueryService");
    }

    public CatalogCapabilities resolve(SellerSecurityPrincipal principal) {
        if (principal == null || principal.actor() == null) {
            return CatalogCapabilities.none();
        }
        Set<String> authorities = principal.actor().authorities();
        boolean canRead = authorities != null && authorities.contains(CatalogAuthorityManifest.READ);
        boolean canWrite = authorities != null && authorities.contains(CatalogAuthorityManifest.WRITE);
        if (!canRead && !canWrite) {
            return CatalogCapabilities.none();
        }

        boolean quickListingMode = isC2cMerchant(principal);
        boolean canManageVariantMatrix = !quickListingMode;
        boolean canListRestrictedCategories = !quickListingMode;
        return new CatalogCapabilities(
                canRead,
                canWrite,
                quickListingMode,
                canManageVariantMatrix,
                canListRestrictedCategories
        );
    }

    private boolean isC2cMerchant(SellerSecurityPrincipal principal) {
        AccessContext context = principal.getAccessContext().orElse(null);
        if (context == null
                || !MerchantScopeManifest.ACCOUNT_SCOPE_KEY.equals(context.scopeKey())
                || context.scopeId() == null
                || context.scopeId().isBlank()) {
            return false;
        }
        String actorId = principal.getPlatformUserId();
        if (actorId == null || actorId.isBlank()) {
            return false;
        }
        try {
            Optional<MerchantResponse> merchant = merchantQueryService.getMerchant(context.scopeId(), actorId);
            return merchant != null
                    && merchant.isPresent()
                    && C2C_SELLER_TYPE.equalsIgnoreCase(merchant.get().businessType());
        } catch (RuntimeException exception) {
            return false;
        }
    }
}
