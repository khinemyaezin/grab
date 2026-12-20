package com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.inventory.FacilityLocationHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.FacilityLocationPageHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.read.SearchLocationsQuery;
import com.inventory.application.model.read.SearchLocationsResult;
import com.inventory.domain.enums.LocationType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class SearchLocationsHttpMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "query", source = "query")
    @Mapping(target = "type", expression = "java(mapLocationType(type))")
    @Mapping(target = "active", source = "active")
    @Mapping(target = "pageable", expression = "java(toPageable(page, size))")
    public abstract SearchLocationsQuery toQuery(
            String merchantId,
            String query,
            String type,
            Boolean active,
            int page,
            int size
    );

    public FacilityLocationPageHttpResponse toResponse(
            Page<SearchLocationsResult> results,
            String merchantId,
            int page,
            int size
    ) {
        if (results == null) {
            return new FacilityLocationPageHttpResponse(List.of(), page, size, 0L);
        }
        List<FacilityLocationHttpResponse> content = results.getContent().stream()
                .map(item -> toLocationResponse(item, merchantId))
                .toList();
        return new FacilityLocationPageHttpResponse(
                content,
                results.getNumber(),
                results.getSize(),
                results.getTotalElements()
        );
    }

    protected LocationType mapLocationType(String type) {
        return type != null && !type.isBlank() ? LocationType.valueOf(type) : null;
    }

    protected Pageable toPageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        return PageRequest.of(safePage, safeSize);
    }

    private FacilityLocationHttpResponse toLocationResponse(SearchLocationsResult item, String merchantId) {
        String id = item.id() != null ? item.id().getValue() : null;
        return new FacilityLocationHttpResponse(
                id,
                merchantId,
                item.code(),
                item.name(),
                item.type(),
                item.active()
        );
    }
}
