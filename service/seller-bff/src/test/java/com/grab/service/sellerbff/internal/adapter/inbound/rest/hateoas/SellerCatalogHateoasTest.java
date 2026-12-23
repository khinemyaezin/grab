package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.ProductModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerQuickListingController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.QuickListingContextResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.QuickListingDetailResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.VariantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerQuickListingQueryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SellerCatalogHateoasTest {

    private SellerMerchantQueryService merchantQueryService;
    private SellerCatalogCapabilityResolver capabilityResolver;
    private SellerCatalogRootController catalogRootController;

    @BeforeEach
    void setUp() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(8080);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        merchantQueryService = mock(SellerMerchantQueryService.class);
        capabilityResolver = new SellerCatalogCapabilityResolver(merchantQueryService);
        catalogRootController = new SellerCatalogRootController(capabilityResolver);
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void catalogRoot_forC2cSeller_exposesQuickListingAndOmitsMatrixLinks() {
        when(merchantQueryService.getMerchant("merchant-c2c", "user-1"))
                .thenReturn(Optional.of(merchantResponse("merchant-c2c", "C2C_SELLER")));

        ResponseEntity<RepresentationModel<?>> response = catalogRootController.root(
                principal("merchant-c2c", Set.of("CATALOG_READ", "CATALOG_WRITE"))
        );
        RepresentationModel<?> body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getLink("get-quick-listing-context")).isPresent();
        assertThat(body.getLink("get-quick-listing")).isPresent();
        assertThat(body.getLink("create-sellable-product")).isPresent();
        assertThat(body.getLink("update-sellable-product")).isPresent();
        assertThat(body.getLink("search-category-leaves")).isPresent();
        assertThat(body.getLink("search-category-leaves").orElseThrow().getHref()).contains("listingRestriction=OPEN");

        assertThat(body.getLink("generate-variation-matrix")).isEmpty();
        assertThat(body.getLink("search-variant-types")).isEmpty();
        assertThat(body.getLink("search-variant-options")).isEmpty();
        assertThat(body.getLink("update-product-variant")).isEmpty();
        assertThat(body.getLink("create-product")).isEmpty();
    }

    @Test
    void catalogRoot_forB2cSeller_exposesMatrixLinksAndOmitsQuickListingLinks() {
        when(merchantQueryService.getMerchant("merchant-b2c", "user-1"))
                .thenReturn(Optional.of(merchantResponse("merchant-b2c", "THIRD_PARTY")));

        ResponseEntity<RepresentationModel<?>> response = catalogRootController.root(
                principal("merchant-b2c", Set.of("CATALOG_READ", "CATALOG_WRITE"))
        );
        RepresentationModel<?> body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getLink("generate-variation-matrix")).isPresent();
        assertThat(body.getLink("search-variant-types")).isPresent();
        assertThat(body.getLink("search-variant-options")).isPresent();
        assertThat(body.getLink("update-product-variant")).isPresent();
        assertThat(body.getLink("create-sellable-product")).isPresent();
        assertThat(body.getLink("search-category-leaves")).isPresent();
        assertThat(body.getLink("search-category-leaves").orElseThrow().getHref()).doesNotContain("listingRestriction=OPEN");

        assertThat(body.getLink("get-quick-listing-context")).isEmpty();
        assertThat(body.getLink("get-quick-listing")).isEmpty();
    }

    @Test
    void catalogRoot_forReadOnlyStaff_omitsAllWriteLinks() {
        when(merchantQueryService.getMerchant("merchant-b2c", "user-1"))
                .thenReturn(Optional.of(merchantResponse("merchant-b2c", "THIRD_PARTY")));

        ResponseEntity<RepresentationModel<?>> response = catalogRootController.root(
                principal("merchant-b2c", Set.of("CATALOG_READ"))
        );
        RepresentationModel<?> body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getLink("list-products")).isPresent();
        assertThat(body.getLink("generate-variation-matrix")).isPresent();
        assertThat(body.getLink("create-sellable-product")).isEmpty();
        assertThat(body.getLink("update-sellable-product")).isEmpty();
        assertThat(body.getLink("create-staged-media-upload")).isEmpty();
    }

    @Test
    void quickListingContext_omitsCreateLinkWhileProvisioning_andIncludesWhenReady() {
        SellerQuickListingQueryService queryService = mock(SellerQuickListingQueryService.class);
        SellerQuickListingController controller = new SellerQuickListingController(queryService, capabilityResolver);
        when(merchantQueryService.getMerchant("merchant-c2c", "user-1"))
                .thenReturn(Optional.of(merchantResponse("merchant-c2c", "C2C_SELLER")));

        SellerSecurityPrincipal c2cWriter = principal("merchant-c2c", Set.of("CATALOG_READ", "CATALOG_WRITE"));

        when(queryService.getContext("merchant-c2c")).thenReturn(new QuickListingContextResponse(
                "PROVISIONING", null, 2, null, null, null, null, null, false
        ));
        EntityModel<QuickListingContextResponse> pending = controller.getQuickListingContext(c2cWriter).getBody();
        assertThat(pending).isNotNull();
        assertThat(pending.getLink("create-sellable-product")).isEmpty();
        assertThat(pending.getLink("create-staged-media-upload")).isEmpty();

        when(queryService.getContext("merchant-c2c")).thenReturn(new QuickListingContextResponse(
                "READY", "USD", 2, "US", "ch-1", "my-shop", "/s/my-shop", "loc-1", true
        ));
        EntityModel<QuickListingContextResponse> ready = controller.getQuickListingContext(c2cWriter).getBody();
        assertThat(ready).isNotNull();
        assertThat(ready.getLink("create-sellable-product")).isPresent();
        assertThat(ready.getLink("create-staged-media-upload")).isPresent();
    }

    @Test
    void quickListingDetail_omitsUpdateLinkWhenUnsupportedOrArchived() {
        SellerQuickListingQueryService queryService = mock(SellerQuickListingQueryService.class);
        SellerQuickListingController controller = new SellerQuickListingController(queryService, capabilityResolver);
        when(merchantQueryService.getMerchant("merchant-c2c", "user-1"))
                .thenReturn(Optional.of(merchantResponse("merchant-c2c", "C2C_SELLER")));
        SellerSecurityPrincipal c2cWriter = principal("merchant-c2c", Set.of("CATALOG_READ", "CATALOG_WRITE"));

        when(queryService.getQuickListing("merchant-c2c", "prod-1")).thenReturn(Optional.of(
                quickListingDetail(true, "ACTIVE")
        ));
        assertThat(controller.getQuickListing("prod-1", c2cWriter).getBody().getLink("update-sellable-product"))
                .isPresent();

        when(queryService.getQuickListing("merchant-c2c", "prod-2")).thenReturn(Optional.of(
                quickListingDetail(false, "ACTIVE")
        ));
        assertThat(controller.getQuickListing("prod-2", c2cWriter).getBody().getLink("update-sellable-product"))
                .isEmpty();

        when(queryService.getQuickListing("merchant-c2c", "prod-3")).thenReturn(Optional.of(
                quickListingDetail(true, "ARCHIVED")
        ));
        assertThat(controller.getQuickListing("prod-3", c2cWriter).getBody().getLink("update-sellable-product"))
                .isEmpty();
    }

    @Test
    void productModelAssembler_emitsQuickListingLinkOnlyForSingleVariantActiveC2cProducts() {
        ProductModelAssembler assembler = new ProductModelAssembler();
        CatalogCapabilities c2cCaps = new CatalogCapabilities(true, true, true, false, false);
        CatalogCapabilities b2cCaps = new CatalogCapabilities(true, true, false, true, true);
        CatalogCapabilities readOnlyCaps = new CatalogCapabilities(true, false, true, false, false);

        ProductResponse singleVariant = productResponse("ACTIVE", 1);
        ProductResponse multiVariant = productResponse("ACTIVE", 2);
        ProductResponse archived = productResponse("ARCHIVED", 1);

        assertThat(assembler.toModel(singleVariant, c2cCaps).getLink("get-quick-listing")).isPresent();
        assertThat(assembler.toModel(singleVariant, c2cCaps).getLink("update-product")).isEmpty();
        assertThat(assembler.toModel(multiVariant, c2cCaps).getLink("get-quick-listing")).isEmpty();
        assertThat(assembler.toModel(archived, c2cCaps).getLink("get-quick-listing")).isEmpty();
        assertThat(assembler.toModel(archived, c2cCaps).getLink("restore-product")).isPresent();

        assertThat(assembler.toModel(singleVariant, b2cCaps).getLink("get-quick-listing")).isEmpty();
        assertThat(assembler.toModel(singleVariant, b2cCaps).getLink("update-product")).isPresent();

        assertThat(assembler.toModel(singleVariant, readOnlyCaps).getLink("get-quick-listing")).isEmpty();
        assertThat(assembler.toModel(singleVariant, readOnlyCaps).getLink("delete-product")).isEmpty();
    }

    private static SellerSecurityPrincipal principal(String merchantId, Set<String> authorities) {
        AccessContext accessContext = new AccessContext("assign-1", "merchant.account", merchantId);
        AuthenticatedActor actor = new AuthenticatedActor(
                "user-1",
                "grab-iam",
                "sub-1",
                "seller@example.com",
                Set.of("MERCHANT_ADMIN"),
                authorities,
                accessContext,
                0L
        );
        return new SellerSecurityPrincipal(actor);
    }

    private static MerchantResponse merchantResponse(String merchantId, String businessType) {
        return new MerchantResponse(
                merchantId,
                businessType,
                "ACTIVE",
                "Test Legal Name",
                "Test Shop",
                null,
                null
        );
    }

    private static QuickListingDetailResponse quickListingDetail(boolean supported, String status) {
        return new QuickListingDetailResponse(
                supported,
                "prod-1",
                1L,
                "var-1",
                1L,
                "SKU-1",
                "Item",
                "cat-1",
                "Category",
                "NEW",
                null,
                "Desc",
                null,
                BigDecimal.TEN,
                "USD",
                2,
                1,
                "inv-1",
                "loc-1",
                "ch-1",
                status,
                "item",
                "/s/my-shop",
                List.of()
        );
    }

    private static ProductResponse productResponse(String status, int variantCount) {
        List<VariantResponse> variants = java.util.stream.IntStream.range(0, variantCount)
                .mapToObj(i -> new VariantResponse(
                        "var-" + i, "var-" + i, "prod-1", "Item", 0L, "SKU-" + i, null,
                        "ACTIVE", "k-" + i, true, 0L, List.of(), List.of(), null, List.of()
                ))
                .toList();
        return new ProductResponse(
                "prod-1", "Item", "cat-1", "Category",
                new ProductResponse.Category("cat-1", "Category"),
                "NEW", null, status, "item", 0L,
                List.of(), List.of(), variants, List.of()
        );
    }
}
