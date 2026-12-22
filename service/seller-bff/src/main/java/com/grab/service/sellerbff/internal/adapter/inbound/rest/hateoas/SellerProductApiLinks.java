package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerProductController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerProductMediaController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerQuickListingController;
import org.springframework.hateoas.Link;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

public final class SellerProductApiLinks {

    private SellerProductApiLinks() {
    }

    public static Link getProduct(String productId) {
        return linkTo(methodOn(SellerProductController.class).getProduct(productId, null))
                .withRel("get-product");
    }

    public static Link getVariant(String productId, String variantId) {
        return linkTo(methodOn(SellerProductController.class).getVariant(productId, variantId, null))
                .withRel("get-variant");
    }

    public static Link updateProduct(String productId) {
        return linkTo(methodOn(SellerProductController.class).updateProduct(productId, null, null))
                .withRel("update-product");
    }

    public static Link deleteProduct(String productId) {
        return linkTo(methodOn(SellerProductController.class).deleteProduct(productId, null))
                .withRel("delete-product");
    }

    public static Link updateProductStatus(String productId) {
        return linkTo(methodOn(SellerProductController.class).updateProductStatus(productId, null, null))
                .withRel("update-product-status");
    }

    public static Link getProductBySlug(String slug) {
        return linkTo(methodOn(SellerProductController.class).getProductBySlug(slug, null))
                .withRel("get-product-by-slug");
    }

    public static Link searchProducts(
            String query,
            String variantStatus,
            String categoryId,
            String productStatus,
            Integer page,
            Integer size
    ) {
        return linkTo(methodOn(SellerProductController.class).searchProducts(
                null, query, variantStatus, categoryId, productStatus, page, size
        )).withRel("search-products");
    }

    public static Link createProduct() {
        return linkTo(methodOn(SellerProductController.class).createProduct(null, null))
                .withRel("create-product");
    }

    public static Link listProducts() {
        return searchProducts(null, null, null, null, 0, 20).expand().withRel("list-products");
    }

    public static Link createStagedMediaUpload() {
        return linkTo(methodOn(SellerProductMediaController.class).createStagedMediaUpload(null, null))
                .withRel("create-staged-media-upload");
    }

    public static Link createProductMediaUpload(String productId) {
        return linkTo(methodOn(SellerProductMediaController.class).createProductMediaUpload(productId, null, null))
                .withRel("create-product-media-upload");
    }

    public static Link replaceProductMedia(String productId) {
        return linkTo(methodOn(SellerProductMediaController.class).replaceProductMedia(productId, null, null))
                .withRel("replace-product-media");
    }

    public static Link replaceProductDescriptions(String productId) {
        return linkTo(methodOn(SellerProductController.class).replaceProductDescriptions(productId, null, null))
                .withRel("replace-product-descriptions");
    }

    public static Link batchVariantImages(String productId, String variantId) {
        return linkTo(methodOn(SellerProductMediaController.class).batchVariantImages(productId, variantId, null, null))
                .withRel("batch-variant-images");
    }

    public static Link publishProduct(String productId) {
        return linkTo(methodOn(SellerProductController.class).publishProduct(productId, null))
                .withRel("publish-product");
    }

    public static Link suspendProduct(String productId) {
        return linkTo(methodOn(SellerProductController.class).suspendProduct(productId, null))
                .withRel("suspend-product");
    }

    public static Link restoreProduct(String productId) {
        return linkTo(methodOn(SellerProductController.class).restoreProduct(productId, null, null))
                .withRel("restore-product");
    }

    public static Link deleteVariant(String productId, String variantId) {
        return linkTo(methodOn(SellerProductController.class).deleteVariant(productId, variantId, null))
                .withRel("delete-variant");
    }

    public static Link restoreVariant(String productId, String variantId) {
        return linkTo(methodOn(SellerProductController.class).restoreVariant(productId, variantId, null))
                .withRel("restore-variant");
    }

    public static Link getQuickListingContext() {
        return linkTo(methodOn(SellerQuickListingController.class).getQuickListingContext(null))
                .withRel("get-quick-listing-context");
    }

    public static Link getQuickListing(String productId) {
        return linkTo(methodOn(SellerQuickListingController.class).getQuickListing(productId, null))
                .withRel("get-quick-listing");
    }
}
