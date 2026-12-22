package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.service.contract.http.merchandising.inventory.FacilityBinHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.HomeDispatchLocationHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.FacilityLocationHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.FacilityLocationPageHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.FacilityZoneHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.InventoryItemHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.InventoryItemPageHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.ReorderSuggestionHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.StockAllocationHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.StockMovementHttpResponse;
import com.grab.service.sellerbff.internal.adapter.outbound.http.mapper.InventoryHttpClientMapper;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriBuilder;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Component
public class InventoryHttpClientAdapter implements SellerInventoryOutboundPort {

    private static final String SERVICE_NAME = "merchandising-service";

    private final WebClient merchandisingWebClient;
    private final WebClientExecutor executor;
    private final InventoryHttpClientMapper mapper;

    public InventoryHttpClientAdapter(
            @Qualifier("merchandisingWebClient") WebClient merchandisingWebClient,
            WebClientExecutor executor,
            InventoryHttpClientMapper mapper) {
        this.merchandisingWebClient = merchandisingWebClient;
        this.executor = executor;
        this.mapper = mapper;
    }

    @Override
    public InventoryItemOutboundResult createItem(CreateItemRecord record) {
        InventoryItemHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/inventory/items")
                        .bodyValue(mapper.toCreateItemRequest(record))
                        .retrieve()
                        .bodyToMono(InventoryItemHttpResponse.class));
        return mapper.toItemResult(response);
    }

    @Override
    public Optional<InventoryItemOutboundResult> findItemById(String itemId) {
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri("/internal/v1/inventory/items/{itemId}", itemId)
                                .retrieve()
                                .bodyToMono(InventoryItemHttpResponse.class))
                .map(mapper::toItemResult);
    }

    @Override
    public InventoryItemPageOutboundResult searchItems(SearchInventoryItemsRecord record) {
        InventoryItemPageHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri(uriBuilder -> {
                            UriBuilder builder = uriBuilder.path("/internal/v1/inventory/items")
                                    .queryParam("page", record.page())
                                    .queryParam("size", record.size());
                            if (record.merchantId() != null && !record.merchantId().isBlank()) {
                                builder.queryParam("merchantId", record.merchantId());
                            }
                            if (record.sku() != null && !record.sku().isBlank()) {
                                builder.queryParam("sku", record.sku());
                            }
                            if (record.locationId() != null && !record.locationId().isBlank()) {
                                builder.queryParam("locationId", record.locationId());
                            }
                            if (record.status() != null && !record.status().isBlank()) {
                                builder.queryParam("status", record.status());
                            }
                            if (record.variantId() != null && !record.variantId().isBlank()) {
                                builder.queryParam("variantId", record.variantId());
                            }
                            return builder.build();
                        })
                        .retrieve()
                        .bodyToMono(InventoryItemPageHttpResponse.class));
        if (response == null) {
            return new InventoryItemPageOutboundResult(List.of(), record.page(), record.size(), 0L);
        }
        return mapper.toItemPageResult(response);
    }

    @Override
    public Optional<StockMovementOutboundResult> findLatestMovement(String itemId) {
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri("/internal/v1/inventory/items/{itemId}/movements/latest", itemId)
                                .retrieve()
                                .bodyToMono(StockMovementHttpResponse.class))
                .map(mapper::toMovementResult);
    }

    @Override
    public AllocationOutboundResult allocateStock(AllocateStockRecord record) {
        StockAllocationHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/inventory/availability/allocate")
                        .bodyValue(mapper.toAllocateRequest(record))
                        .retrieve()
                        .bodyToMono(StockAllocationHttpResponse.class));
        return mapper.toAllocationResult(response);
    }

    @Override
    public void deallocateStock(DeallocateStockRecord record) {
        executor.run(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/inventory/availability/deallocate")
                        .bodyValue(mapper.toDeallocateRequest(record))
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public List<ReorderSuggestionOutboundResult> listReorderSuggestions(String merchantId, String locationId, String sku) {
        List<ReorderSuggestionHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri(uriBuilder -> {
                            var b = uriBuilder.path("/internal/v1/inventory/availability/reorder-suggestions");
                            if (merchantId != null && !merchantId.isBlank()) {
                                b.queryParam("merchantId", merchantId);
                            }
                            if (locationId != null && !locationId.isBlank()) {
                                b.queryParam("locationId", locationId);
                            }
                            if (sku != null) {
                                b.queryParam("sku", sku);
                            }
                            return b.build();
                        })
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<ReorderSuggestionHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toReorderList(responses);
    }

    @Override
    public FacilityLocationOutboundResult createLocation(CreateLocationRecord record) {
        FacilityLocationHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/inventory/facilities/locations")
                        .bodyValue(mapper.toCreateLocationRequest(record))
                        .retrieve()
                        .bodyToMono(FacilityLocationHttpResponse.class));
        return mapper.toLocationResult(response);
    }

    @Override
    public Optional<FacilityLocationOutboundResult> findLocationById(String locationId) {
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri("/internal/v1/inventory/facilities/locations/{locationId}", locationId)
                                .retrieve()
                                .bodyToMono(FacilityLocationHttpResponse.class))
                .map(mapper::toLocationResult);
    }

    @Override
    public FacilityLocationPageOutboundResult searchLocations(SearchLocationsRecord record) {
        FacilityLocationPageHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri(uriBuilder -> {
                            UriBuilder builder = uriBuilder.path("/internal/v1/inventory/facilities/locations")
                                    .queryParam("page", record.page())
                                    .queryParam("size", record.size());
                            if (record.merchantId() != null && !record.merchantId().isBlank()) {
                                builder.queryParam("merchantId", record.merchantId());
                            }
                            if (record.query() != null && !record.query().isBlank()) {
                                builder.queryParam("query", record.query());
                            }
                            if (record.type() != null && !record.type().isBlank()) {
                                builder.queryParam("type", record.type());
                            }
                            if (record.active() != null) {
                                builder.queryParam("active", record.active());
                            }
                            return builder.build();
                        })
                        .retrieve()
                        .bodyToMono(FacilityLocationPageHttpResponse.class));
        if (response == null) {
            return new FacilityLocationPageOutboundResult(List.of(), record.page(), record.size(), 0L);
        }
        return mapper.toLocationPageResult(response);
    }

    @Override
    public void activateLocation(String locationId) {
        executor.run(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/inventory/facilities/locations/{locationId}/activate", locationId)
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public void deactivateLocation(String locationId) {
        executor.run(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/inventory/facilities/locations/{locationId}/deactivate", locationId)
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public void deleteLocation(String locationId) {
        executor.run(SERVICE_NAME, () ->
                merchandisingWebClient.delete()
                        .uri("/internal/v1/inventory/facilities/locations/{locationId}", locationId)
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public FacilityZoneOutboundResult createZone(CreateZoneRecord record) {
        FacilityZoneHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/inventory/facilities/locations/{locationId}/zones", record.locationId())
                        .bodyValue(mapper.toCreateZoneRequest(record))
                        .retrieve()
                        .bodyToMono(FacilityZoneHttpResponse.class));
        return mapper.toZoneResult(response);
    }

    @Override
    public Optional<FacilityZoneOutboundResult> findZoneById(String zoneId) {
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri("/internal/v1/inventory/facilities/zones/{zoneId}", zoneId)
                                .retrieve()
                                .bodyToMono(FacilityZoneHttpResponse.class))
                .map(mapper::toZoneResult);
    }

    @Override
    public void activateZone(String zoneId) {
        executor.run(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/inventory/facilities/zones/{zoneId}/activate", zoneId)
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public void deactivateZone(String zoneId) {
        executor.run(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/inventory/facilities/zones/{zoneId}/deactivate", zoneId)
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public void deleteZone(String zoneId) {
        executor.run(SERVICE_NAME, () ->
                merchandisingWebClient.delete()
                        .uri("/internal/v1/inventory/facilities/zones/{zoneId}", zoneId)
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public FacilityBinOutboundResult createBin(CreateBinRecord record) {
        FacilityBinHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/inventory/facilities/zones/{zoneId}/bins", record.zoneId())
                        .bodyValue(mapper.toCreateBinRequest(record))
                        .retrieve()
                        .bodyToMono(FacilityBinHttpResponse.class));
        return mapper.toBinResult(response);
    }

    @Override
    public Optional<FacilityBinOutboundResult> findBinById(String binId) {
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri("/internal/v1/inventory/facilities/bins/{binId}", binId)
                                .retrieve()
                                .bodyToMono(FacilityBinHttpResponse.class))
                .map(mapper::toBinResult);
    }

    @Override
    public void activateBin(String binId) {
        executor.run(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/inventory/facilities/bins/{binId}/activate", binId)
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public void deactivateBin(String binId) {
        executor.run(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/inventory/facilities/bins/{binId}/deactivate", binId)
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public void deleteBin(String binId) {
        executor.run(SERVICE_NAME, () ->
                merchandisingWebClient.delete()
                        .uri("/internal/v1/inventory/facilities/bins/{binId}", binId)
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public Optional<HomeDispatchOutboundResult> getHomeDispatch(String merchantId, String websiteSalesChannelId) {
        Optional<HomeDispatchLocationHttpResponse> response = executor.callOptional(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri(uriBuilder -> {
                            UriBuilder builder = uriBuilder
                                    .path("/internal/v1/inventory/facilities/home-dispatch")
                                    .queryParam("merchantId", merchantId);
                            if (websiteSalesChannelId != null && !websiteSalesChannelId.isBlank()) {
                                builder.queryParam("websiteSalesChannelId", websiteSalesChannelId);
                            }
                            return builder.build();
                        })
                        .retrieve()
                        .bodyToMono(HomeDispatchLocationHttpResponse.class));
        return response.map(this::toHomeDispatchResult);
    }

    private HomeDispatchOutboundResult toHomeDispatchResult(HomeDispatchLocationHttpResponse response) {
        if (response == null) {
            return null;
        }
        return new HomeDispatchOutboundResult(
                response.locationId(),
                response.code(),
                response.name(),
                response.active(),
                response.routedToWebsite()
        );
    }
}
