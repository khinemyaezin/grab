package com.grab.service.merchandising.catalog.internal.adapter.inbound.http;

import com.catalog.application.model.read.CategoryChildrenResult;
import com.catalog.application.model.read.CategoryLeavesResult;
import com.catalog.application.model.read.CategoryNodeResult;
import com.catalog.application.model.read.CategoryResult;
import com.catalog.application.model.read.GetCategoryChildrenQuery;
import com.catalog.application.model.read.GetCategoryLeafNodesByNameQuery;
import com.catalog.application.model.read.GetCategoryQuery;
import com.catalog.application.model.read.GetCategoryTreeQuery;
import com.catalog.application.model.write.DeleteCategoryCommand;
import com.catalog.application.model.write.SaveCategoryCommand;
import com.catalog.application.model.write.SaveCategoryResult;
import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.security.core.scope.ScopeHierarchyGraph;
import com.inventory.application.security.InventoryScopeManifest;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.contract.http.merchandising.catalog.CatalogCategoryHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CategoryTreeNodeHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CreateCategoryHttpRequest;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.DeleteCategoryHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.GetCategoryChildrenHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.GetCategoryHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.GetCategoryLeavesHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.GetCategoryTreeHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.SaveCategoryHttpMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/v1/catalog/categories")
public class CatalogCategoryHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final SaveCategoryHttpMapper saveCategoryMapper;
    private final DeleteCategoryHttpMapper deleteCategoryMapper;
    private final GetCategoryHttpMapper getCategoryMapper;
    private final GetCategoryTreeHttpMapper getCategoryTreeMapper;
    private final GetCategoryChildrenHttpMapper getCategoryChildrenMapper;
    private final GetCategoryLeavesHttpMapper getCategoryLeavesMapper;

    public CatalogCategoryHttpAdapter(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            SaveCategoryHttpMapper saveCategoryMapper,
            DeleteCategoryHttpMapper deleteCategoryMapper,
            GetCategoryHttpMapper getCategoryMapper,
            GetCategoryTreeHttpMapper getCategoryTreeMapper,
            GetCategoryChildrenHttpMapper getCategoryChildrenMapper,
            GetCategoryLeavesHttpMapper getCategoryLeavesMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.saveCategoryMapper = saveCategoryMapper;
        this.deleteCategoryMapper = deleteCategoryMapper;
        this.getCategoryMapper = getCategoryMapper;
        this.getCategoryTreeMapper = getCategoryTreeMapper;
        this.getCategoryChildrenMapper = getCategoryChildrenMapper;
        this.getCategoryLeavesMapper = getCategoryLeavesMapper;
    }

    @PostMapping
    @RequireScope(allowedScopes = ScopeHierarchyGraph.ROOT_SCOPE_KEY)
    public ResponseEntity<CatalogCategoryHttpResponse> createCategory(@RequestBody CreateCategoryHttpRequest request) {
        SaveCategoryCommand command = saveCategoryMapper.toCommand(request);
        SaveCategoryResult result = commandBus.dispatch(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(saveCategoryMapper.toResponse(result, request));
    }

    @DeleteMapping("/{categoryId}")
    @RequireScope(allowedScopes = ScopeHierarchyGraph.ROOT_SCOPE_KEY)
    public ResponseEntity<Void> deleteCategory(@PathVariable String categoryId) {
        DeleteCategoryCommand command = deleteCategoryMapper.toCommand(categoryId);
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{categoryId}")
    @RequireScope(allowedScopes = {
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY
    })
    public ResponseEntity<CatalogCategoryHttpResponse> findCategoryById(@PathVariable String categoryId) {
        GetCategoryQuery query = getCategoryMapper.toQuery(categoryId);
        try {
            CategoryResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(getCategoryMapper.toResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @GetMapping("/tree")
    @RequireScope(allowedScopes = {
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY
    })
    public ResponseEntity<CategoryTreeNodeHttpResponse> getCategoryTree(
            @RequestParam(required = false) String rootCategoryId) {
        GetCategoryTreeQuery query = getCategoryTreeMapper.toQuery(rootCategoryId);
        CategoryNodeResult result = queryBus.dispatch(query);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(getCategoryTreeMapper.toResponse(result));
    }

    @GetMapping("/{categoryId}/children")
    @RequireScope(allowedScopes = {
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY
    })
    public ResponseEntity<List<CatalogCategoryHttpResponse>> getChildCategories(@PathVariable String categoryId) {
        GetCategoryChildrenQuery query = getCategoryChildrenMapper.toQuery(categoryId);
        CategoryChildrenResult result = queryBus.dispatch(query);
        return ResponseEntity.ok(getCategoryChildrenMapper.toResponse(result));
    }

    @GetMapping("/leaves")
    @RequireScope(allowedScopes = {
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY
    })
    public ResponseEntity<List<CatalogCategoryHttpResponse>> getLeafCategories(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String listingRestriction) {
        GetCategoryLeafNodesByNameQuery query = getCategoryLeavesMapper.toQuery(name, listingRestriction);
        CategoryLeavesResult result = queryBus.dispatch(query);
        return ResponseEntity.ok(getCategoryLeavesMapper.toResponse(result));
    }
}
