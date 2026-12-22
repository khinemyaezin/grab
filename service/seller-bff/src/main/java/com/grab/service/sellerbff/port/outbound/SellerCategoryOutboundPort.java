package com.grab.service.sellerbff.port.outbound;

import java.util.List;
import java.util.Optional;

/**
 * Seller Outbound Port for Category taxonomy operations.
 */
public interface SellerCategoryOutboundPort {

    CategoryOutboundResult saveCategory(SaveCategoryRecord record);

    Optional<CategoryOutboundResult> findCategoryById(String categoryId);

    CategoryNodeOutboundResult getCategoryTree(String rootId);

    List<CategoryOutboundResult> findChildren(String categoryId);

    List<CategoryOutboundResult> findLeafCategories(String name, String listingRestriction);

    void deleteCategory(String categoryId);

    record SaveCategoryRecord(
            String name,
            String parentId,
            Boolean active,
            Boolean listingAllowed,
            String listingRestriction
    ) {}

    record CategoryOutboundResult(
            String id,
            String name,
            String parentId,
            boolean active,
            boolean listingAllowed,
            String listingRestriction
    ) {}

    record CategoryNodeOutboundResult(
            String id,
            String name,
            String slug,
            boolean active,
            boolean listingAllowed,
            String listingRestriction,
            List<CategoryNodeOutboundResult> children
    ) {}
}
