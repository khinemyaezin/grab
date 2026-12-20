package com.grab.service.channel.region.internal.adapter.inbound.http;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.channel.region.internal.adapter.inbound.http.mapper.FindRegionByCountryHttpMapper;
import com.grab.service.channel.region.internal.adapter.inbound.http.mapper.GetRegionHttpMapper;
import com.grab.service.contract.http.channel.region.RegionHttpResponse;
import com.region.application.model.read.FindRegionByCountryQuery;
import com.region.application.model.read.GetRegionQuery;
import com.region.application.model.read.ListActiveCountryCodesQuery;
import com.region.application.model.read.RegionResult;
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
@RequestMapping("/internal/v1/regions")
public class RegionHttpAdapter {

    private final QueryBus queryBus;
    private final GetRegionHttpMapper getRegionMapper;
    private final FindRegionByCountryHttpMapper findByCountryMapper;

    public RegionHttpAdapter(
            @Qualifier("channelQueryBus") QueryBus queryBus,
            GetRegionHttpMapper getRegionMapper,
            FindRegionByCountryHttpMapper findByCountryMapper) {
        this.queryBus = queryBus;
        this.getRegionMapper = getRegionMapper;
        this.findByCountryMapper = findByCountryMapper;
    }

    @GetMapping("/{regionId}")
    public ResponseEntity<RegionHttpResponse> findRegionById(@PathVariable String regionId) {
        if (regionId == null || regionId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        GetRegionQuery query = getRegionMapper.toQuery(regionId);
        Optional<RegionResult> result = queryBus.dispatch(query);
        return result.map(getRegionMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/by-country/{countryCode}")
    public ResponseEntity<RegionHttpResponse> findRegionByCountryCode(@PathVariable String countryCode) {
        if (countryCode == null || countryCode.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        FindRegionByCountryQuery query = findByCountryMapper.toQuery(countryCode);
        Optional<RegionResult> result = queryBus.dispatch(query);
        return result.map(findByCountryMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/supported-countries")
    public ResponseEntity<List<String>> listSupportedCountryCodes() {
        ListActiveCountryCodesQuery query = new ListActiveCountryCodesQuery();
        List<String> codes = queryBus.dispatch(query);
        if (codes == null) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(codes);
    }
}
