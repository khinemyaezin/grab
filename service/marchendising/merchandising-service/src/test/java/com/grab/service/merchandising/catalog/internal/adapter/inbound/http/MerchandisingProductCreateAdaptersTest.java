package com.grab.service.merchandising.catalog.internal.adapter.inbound.http;

import com.catalog.application.model.read.VariationMatrixQuery;
import com.catalog.application.model.read.VariationMatrixResult;
import com.catalog.application.model.write.CreateStagedMediaUploadCommand;
import com.catalog.application.model.write.ProductMediaUploadResult;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.Id;
import com.grab.service.contract.http.merchandising.catalog.CreateStagedMediaUploadHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.ProductMediaUploadHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.VariationMatrixHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.VariationMatrixHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.FacilityLocationPageHttpResponse;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.CreateProductMediaUploadHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.CreateStagedMediaUploadHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.GenerateVariationMatrixHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.ReplaceProductMediaHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.SetVariantMediaHttpMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.InventoryFacilityHttpAdapter;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.InventoryFacilityHttpMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.SearchLocationsHttpMapper;
import com.inventory.application.model.read.SearchLocationsQuery;
import com.inventory.application.model.read.SearchLocationsResult;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MerchandisingProductCreateAdaptersTest {

    @Test
    void stagedMediaUploadAdapterDispatchesCommandAndMapsResponse() {
        CommandBus commandBus = mock(CommandBus.class);
        CreateStagedMediaUploadHttpMapper mapper = mock(CreateStagedMediaUploadHttpMapper.class);
        CatalogMediaHttpAdapter adapter = new CatalogMediaHttpAdapter(
                commandBus,
                mapper,
                mock(CreateProductMediaUploadHttpMapper.class),
                mock(ReplaceProductMediaHttpMapper.class),
                mock(SetVariantMediaHttpMapper.class)
        );

        CreateStagedMediaUploadHttpRequest request = new CreateStagedMediaUploadHttpRequest(
                "merchant-1",
                "photo.png",
                "image/png",
                4096L
        );
        Id merchantId = mock(Id.class);
        CreateStagedMediaUploadCommand command = new CreateStagedMediaUploadCommand(
                merchantId,
                "photo.png",
                "image/png",
                4096L
        );
        Instant expiresAt = Instant.parse("2026-12-08T12:00:00Z");
        ProductMediaUploadResult result = new ProductMediaUploadResult(
                "https://s3.example.com/upload",
                "PUT",
                Map.of("Content-Type", "image/png"),
                "staged/key",
                expiresAt
        );
        ProductMediaUploadHttpResponse expected = new ProductMediaUploadHttpResponse(
                "https://s3.example.com/upload",
                "PUT",
                Map.of("Content-Type", "image/png"),
                "staged/key",
                expiresAt
        );
        when(mapper.toCommand(request)).thenReturn(command);
        when(commandBus.dispatch(command)).thenReturn(result);
        when(mapper.toResponse(result)).thenReturn(expected);

        ResponseEntity<ProductMediaUploadHttpResponse> response = adapter.createStagedMediaUpload(request);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isEqualTo(expected);
    }

    @Test
    void variationMatrixAdapterDispatchesQueryAndMapsResponse() {
        QueryBus queryBus = mock(QueryBus.class);
        GenerateVariationMatrixHttpMapper mapper = mock(GenerateVariationMatrixHttpMapper.class);
        CatalogVariationMatrixHttpAdapter adapter = new CatalogVariationMatrixHttpAdapter(queryBus, mapper);

        VariationMatrixHttpRequest request = new VariationMatrixHttpRequest(List.of(), List.of());
        VariationMatrixQuery query = new VariationMatrixQuery(List.of(), List.of());
        VariationMatrixResult result = new VariationMatrixResult(List.of(), List.of(), List.of());
        VariationMatrixHttpResponse expected = new VariationMatrixHttpResponse(List.of(), List.of(), List.of());

        when(mapper.toQuery(request)).thenReturn(query);
        when(queryBus.dispatch(query)).thenReturn(result);
        when(mapper.toResponse(result)).thenReturn(expected);

        ResponseEntity<VariationMatrixHttpResponse> response = adapter.generateVariationMatrix(request);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isEqualTo(expected);
    }

    @Test
    void facilityLocationAdapterSearchesLocations() {
        CommandBus commandBus = mock(CommandBus.class);
        QueryBus queryBus = mock(QueryBus.class);
        InventoryFacilityHttpMapper facilityMapper = mock(InventoryFacilityHttpMapper.class);
        SearchLocationsHttpMapper searchMapper = mock(SearchLocationsHttpMapper.class);
        InventoryFacilityHttpAdapter adapter = new InventoryFacilityHttpAdapter(
                commandBus,
                queryBus,
                facilityMapper,
                searchMapper
        );

        Id merchantId = mock(Id.class);
        SearchLocationsQuery query = new SearchLocationsQuery(
                merchantId,
                null,
                null,
                true,
                PageRequest.of(0, 50)
        );
        Page<SearchLocationsResult> page = new PageImpl<>(List.of(), PageRequest.of(0, 50), 0L);
        FacilityLocationPageHttpResponse expected = new FacilityLocationPageHttpResponse(List.of(), 0, 50, 0L);

        when(searchMapper.toQuery("merchant-1", null, null, true, 0, 50)).thenReturn(query);
        when(queryBus.dispatch(query)).thenReturn(page);
        when(searchMapper.toResponse(page, "merchant-1", 0, 50)).thenReturn(expected);

        ResponseEntity<FacilityLocationPageHttpResponse> response = adapter.searchLocations(
                "merchant-1",
                null,
                null,
                true,
                0,
                50
        );

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isEqualTo(expected);
    }
}
