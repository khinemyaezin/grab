package com.grab.service.merchandising.catalog.internal.adapter.inbound.http;

import com.catalog.application.model.read.VariationMatrixQuery;
import com.catalog.application.model.read.VariationMatrixResult;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.contract.http.merchandising.catalog.VariationMatrixHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.VariationMatrixHttpResponse;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.GenerateVariationMatrixHttpMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/catalog/variation-matrix")
public class CatalogVariationMatrixHttpAdapter {

    private final QueryBus queryBus;
    private final GenerateVariationMatrixHttpMapper generateVariationMatrixMapper;

    public CatalogVariationMatrixHttpAdapter(
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            GenerateVariationMatrixHttpMapper generateVariationMatrixMapper
    ) {
        this.queryBus = queryBus;
        this.generateVariationMatrixMapper = generateVariationMatrixMapper;
    }

    @PostMapping
    public ResponseEntity<VariationMatrixHttpResponse> generateVariationMatrix(
            @RequestBody VariationMatrixHttpRequest request
    ) {
        VariationMatrixQuery query = generateVariationMatrixMapper.toQuery(request);
        VariationMatrixResult result = queryBus.dispatch(query);
        VariationMatrixHttpResponse response = generateVariationMatrixMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }
}
