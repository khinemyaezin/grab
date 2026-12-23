package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.FacilityLocationModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.ProductMediaUploadModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.ProductModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.ProductSummaryModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.VariantModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.VariationMatrixModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateProductMediaUploadRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.VariationMatrixRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.FacilityLocationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductMediaUploadResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.VariantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.VariationMatrixResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerApiRootController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerCatalogCapabilityResolver;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerCatalogRootController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerInventoryRootController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerPricingRootController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerInventoryCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerInventoryQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerProductCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerProductQueryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SellerProductCreateFlowControllersTest {

    @BeforeEach
    void setUpRequestContext() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(8080);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void tearDownRequestContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void rootControllersExposeCreateProductDiscoveryAndEventStreamLinks() {
        SellerApiRootController apiRootController = new SellerApiRootController();
        ResponseEntity<RepresentationModel<?>> apiRoot = apiRootController.root();
        assertThat(apiRoot.getBody()).isNotNull();
        Optional<Link> eventStreamLink = apiRoot.getBody().getLink("event-stream");
        assertThat(eventStreamLink).isPresent();
        assertThat(eventStreamLink.get().getHref()).endsWith("/api/v1/events/stream");

        SellerMerchantQueryService merchantQueryService = mock(SellerMerchantQueryService.class);
        SellerCatalogRootController catalogRootController = new SellerCatalogRootController(
                new SellerCatalogCapabilityResolver(merchantQueryService)
        );
        ResponseEntity<RepresentationModel<?>> catalogRoot = catalogRootController.root(testPrincipal());
        assertThat(catalogRoot.getBody()).isNotNull();
        Optional<Link> stagedUploadLink = catalogRoot.getBody().getLink("create-staged-media-upload");
        assertThat(stagedUploadLink).isPresent();
        assertThat(stagedUploadLink.get().getHref()).endsWith("/api/v1/catalog/media/staged-uploads");

        Optional<Link> matrixLink = catalogRoot.getBody().getLink("generate-variation-matrix");
        assertThat(matrixLink).isPresent();
        assertThat(matrixLink.get().getHref()).endsWith("/api/v1/catalog/variation-matrix");

        assertThat(catalogRoot.getBody().getLink("update-sellable-product")).isPresent();
        assertThat(catalogRoot.getBody().getLink("get-update-sellable-product")).isPresent();
        assertThat(catalogRoot.getBody().getLink("update-product-variant")).isPresent();
        assertThat(catalogRoot.getBody().getLink("get-update-product-variant")).isPresent();
        assertThat(catalogRoot.getBody().getLink("create-product-media-upload")).isPresent();
        assertThat(catalogRoot.getBody().getLink("replace-product-media")).isPresent();
        assertThat(catalogRoot.getBody().getLink("replace-product-descriptions")).isPresent();
        assertThat(catalogRoot.getBody().getLink("batch-variant-images")).isPresent();

        SellerPricingRootController pricingRootController = new SellerPricingRootController();
        ResponseEntity<RepresentationModel<?>> pricingRoot = pricingRootController.root();
        assertThat(pricingRoot.getBody()).isNotNull();
        assertThat(pricingRoot.getBody().getLink("list-variant-price-links")).isPresent();

        SellerInventoryRootController inventoryRootController = new SellerInventoryRootController();
        ResponseEntity<RepresentationModel<?>> inventoryRoot = inventoryRootController.root();
        assertThat(inventoryRoot.getBody()).isNotNull();
        Optional<Link> searchLocationsLink = inventoryRoot.getBody().getLink("search-locations");
        assertThat(searchLocationsLink).isPresent();
        assertThat(searchLocationsLink.get().getHref())
                .contains("/api/v1/facilities/locations")
                .contains("page")
                .contains("size");
        assertThat(inventoryRoot.getBody().getLink("search-inventory-items")).isPresent();
    }

    @Test
    void stagedMediaUploadControllerDelegatesAndAssemblesModel() {
        SellerProductCommandService commandService = mock(SellerProductCommandService.class);
        ProductMediaUploadModelAssembler assembler = new ProductMediaUploadModelAssembler();
        SellerProductMediaController controller = new SellerProductMediaController(commandService, assembler);

        CreateProductMediaUploadRequest request = new CreateProductMediaUploadRequest(
                "hero.jpg",
                "image/jpeg",
                12345L
        );
        Instant expiresAt = Instant.parse("2026-12-08T12:00:00Z");
        ProductMediaUploadResponse uploadResponse = new ProductMediaUploadResponse(
                "https://s3.example.com/presigned",
                "PUT",
                Map.of("Content-Type", "image/jpeg"),
                "staged/merchant-3/hero.jpg",
                expiresAt
        );
        when(commandService.createStagedMediaUpload("merchant-3", request)).thenReturn(uploadResponse);

        ResponseEntity<EntityModel<ProductMediaUploadResponse>> response =
                controller.createStagedMediaUpload(request, testPrincipal());

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getContent()).isEqualTo(uploadResponse);
        assertThat(response.getBody().getLink("create-staged-media-upload")).isPresent();
    }

    @Test
    void variationMatrixControllerDelegatesAndAssemblesModel() {
        SellerProductQueryService queryService = mock(SellerProductQueryService.class);
        VariationMatrixModelAssembler assembler = new VariationMatrixModelAssembler();
        SellerVariationMatrixController controller = new SellerVariationMatrixController(queryService, assembler);

        VariationMatrixRequest request = new VariationMatrixRequest(
                List.of(),
                List.of(new VariationMatrixRequest.VariantType(
                        "type-color",
                        List.of(new VariationMatrixRequest.VariantOption("opt-red"))
                ))
        );
        VariationMatrixResponse matrixResponse = new VariationMatrixResponse(
                List.of(new VariationMatrixResponse.Variant(
                        "type-color:opt-red",
                        null,
                        List.of(new VariationMatrixResponse.Variation("opt-red", "type-color"))
                )),
                List.of(),
                List.of(new VariationMatrixResponse.VariantType(
                        "type-color",
                        List.of(new VariationMatrixResponse.VariantOption("opt-red"))
                ))
        );
        when(queryService.generateVariationMatrix(request)).thenReturn(matrixResponse);

        ResponseEntity<EntityModel<VariationMatrixResponse>> response = controller.generateVariationMatrix(request);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getContent()).isEqualTo(matrixResponse);
        assertThat(response.getBody().getLink("generate-variation-matrix")).isPresent();
    }

    @Test
    void facilityLocationControllerSearchesLocationsAndReturnsPagedModel() {
        SellerInventoryCommandService commandService = mock(SellerInventoryCommandService.class);
        SellerInventoryQueryService queryService = mock(SellerInventoryQueryService.class);
        FacilityLocationModelAssembler assembler = new FacilityLocationModelAssembler();
        SellerFacilityLocationController controller = new SellerFacilityLocationController(
                commandService,
                queryService,
                assembler
        );

        FacilityLocationResponse location = new FacilityLocationResponse(
                "loc-1",
                "merchant-3",
                "WH-01",
                "Main Warehouse",
                "WAREHOUSE",
                true
        );
        Page<FacilityLocationResponse> page = new PageImpl<>(
                List.of(location),
                PageRequest.of(0, 100),
                1L
        );
        when(queryService.searchLocations("merchant-3", null, null, true, 0, 100)).thenReturn(page);

        ResponseEntity<PagedModel<EntityModel<FacilityLocationResponse>>> response =
                controller.searchLocations(testPrincipal(), null, null, true, 0, 100);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getContent()).hasSize(1);
        assertThat(response.getBody().getLink("search-locations")).isPresent();
        assertThat(response.getBody().getLink("create-location")).isPresent();
    }

    @Test
    void getProductReturnsFullEnrichedProductShapeForPostCreateRedirect() {
        SellerProductCommandService commandService = mock(SellerProductCommandService.class);
        SellerProductQueryService queryService = mock(SellerProductQueryService.class);
        SellerMerchantQueryService merchantQueryService = mock(SellerMerchantQueryService.class);
        SellerProductController controller = new SellerProductController(
                commandService,
                queryService,
                new ProductModelAssembler(),
                new ProductSummaryModelAssembler(),
                new VariantModelAssembler(),
                new SellerCatalogCapabilityResolver(merchantQueryService)
        );

        ProductResponse fullProduct = new ProductResponse(
                "prod-1",
                "Classic Tee",
                "cat-1",
                "T-Shirts",
                new ProductResponse.Category("cat-1", "T-Shirts"),
                "NEW",
                null,
                "ACTIVE",
                "classic-tee",
                0L,
                List.of(new ProductResponse.Description("desc-1", "overview", "Overview", "Soft cotton")),
                List.of(new ProductResponse.Media("med-1", "key-1", "https://cdn/1.jpg", "image/jpeg", 0)),
                List.of(new VariantResponse(
                        "var-1",
                        "var-1",
                        "prod-1",
                        "Classic Tee",
                        0L,
                        "SKU-1",
                        null,
                        "ACTIVE",
                        "standalone",
                        true,
                        0L,
                        List.of(),
                        List.of("med-1"),
                        "med-1",
                        List.of(new VariantResponse.Publication("sc-1"))
                )),
                List.of()
        );
        when(queryService.getProduct("merchant-3", "prod-1")).thenReturn(Optional.of(fullProduct));

        ResponseEntity<EntityModel<ProductResponse>> response = controller.getProduct("prod-1", testPrincipal());

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        ProductResponse body = response.getBody().getContent();
        assertThat(body).isNotNull();
        assertThat(body.category()).isEqualTo(new ProductResponse.Category("cat-1", "T-Shirts"));
        assertThat(body.descriptions()).hasSize(1);
        assertThat(body.medias()).hasSize(1);
        assertThat(body.variantTypes()).isEmpty();
        assertThat(body.variants()).hasSize(1);
        assertThat(body.variants().get(0).publications()).containsExactly(new VariantResponse.Publication("sc-1"));
    }

    private static SellerSecurityPrincipal testPrincipal() {
        AccessContext accessContext = new AccessContext("assign-1", "merchant.account", "merchant-3");
        AuthenticatedActor actor = new AuthenticatedActor(
                "user-7",
                "grab-iam",
                "sub-7",
                "seller@example.com",
                Set.of("MERCHANT_OWNER"),
                Set.of("CATALOG_READ", "CATALOG_WRITE", "INVENTORY_READ"),
                accessContext,
                0L
        );
        return new SellerSecurityPrincipal(actor);
    }
}
