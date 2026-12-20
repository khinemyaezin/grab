package com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.inventory.InventoryItemHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.InventoryItemPageHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.read.SearchInventoryQuery;
import com.inventory.application.model.read.SearchInventoryResult;
import com.inventory.domain.enums.InventoryStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class SearchInventoryHttpMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "sku", source = "sku")
    @Mapping(target = "locationId", source = "locationId")
    @Mapping(target = "status", expression = "java(mapStatus(status))")
    @Mapping(target = "variantId", source = "variantId")
    @Mapping(target = "pageable", expression = "java(toPageable(page, size))")
    public abstract SearchInventoryQuery toQuery(
            String merchantId,
            String sku,
            String locationId,
            String status,
            String variantId,
            int page,
            int size
    );

    public InventoryItemPageHttpResponse toResponse(
            Page<SearchInventoryResult> results,
            int page,
            int size
    ) {
        if (results == null) {
            return new InventoryItemPageHttpResponse(List.of(), page, size, 0L);
        }
        List<InventoryItemHttpResponse> content = results.getContent().stream()
                .map(this::toItemResponse)
                .toList();
        return new InventoryItemPageHttpResponse(
                content,
                results.getNumber(),
                results.getSize(),
                results.getTotalElements()
        );
    }

    protected abstract InventoryItemHttpResponse toItemResponse(SearchInventoryResult result);

    protected InventoryStatus mapStatus(String status) {
        return status != null && !status.isBlank() ? InventoryStatus.valueOf(status) : null;
    }

    protected Pageable toPageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        return PageRequest.of(safePage, safeSize);
    }
}
