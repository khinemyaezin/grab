package com.grab.service.channel.saleschannel.internal.adapter.inbound.http;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.Id;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper.GetSalesChannelSliceHttpMapper;
import com.grab.service.channel.saleschannel.internal.config.SalesChannelReadTransactional;
import com.grab.service.contract.http.channel.saleschannel.SalesChannelSliceHttpResponse;
import com.saleschannel.application.model.read.FindSalesChannelSliceQuery;
import com.saleschannel.application.model.read.FindSalesChannelSliceResult;
import com.saleschannel.application.model.read.ListEnabledSalesChannelRegionsQuery;
import com.saleschannel.application.port.inbound.FindSalesChannelSliceUseCase;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/internal/v1/sales-channels/{salesChannelId}/context")
public class SalesChannelContextHttpAdapter {

    private final QueryBus queryBus;
    private final GetSalesChannelSliceHttpMapper sliceMapper;
    private final FindSalesChannelSliceUseCase findSlice;

    public SalesChannelContextHttpAdapter(
            @Qualifier("channelQueryBus") QueryBus queryBus,
            GetSalesChannelSliceHttpMapper sliceMapper,
            FindSalesChannelSliceUseCase findSlice) {
        this.queryBus = queryBus;
        this.sliceMapper = sliceMapper;
        this.findSlice = findSlice;
    }

    @GetMapping("/slice")
    @SalesChannelReadTransactional
    public ResponseEntity<SalesChannelSliceHttpResponse> findChannelSlice(@PathVariable String salesChannelId) {
        FindSalesChannelSliceQuery query = sliceMapper.toQuery(salesChannelId);
        Optional<FindSalesChannelSliceResult> result = findSlice.execute(query);
        return result.map(sliceMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/enabled")
    @SalesChannelReadTransactional
    public ResponseEntity<Boolean> isEnabled(@PathVariable String salesChannelId) {
        FindSalesChannelSliceQuery query = sliceMapper.toQuery(salesChannelId);
        Optional<FindSalesChannelSliceResult> result = findSlice.execute(query);
        return ResponseEntity.ok(result.map(FindSalesChannelSliceResult::enabled).orElse(false));
    }

    @GetMapping("/regions")
    public ResponseEntity<List<String>> findRegionsForChannel(@PathVariable String salesChannelId) {
        ListEnabledSalesChannelRegionsQuery query = sliceMapper.toRegionsQuery(salesChannelId);
        List<Id> regionIds = queryBus.dispatch(query);
        if (regionIds == null || regionIds.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(regionIds.stream().map(Id::getValue).toList());
    }
}
