package com.grab.service.merchandising.pricing.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.pricing.CalculatePriceHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.CalculatedPriceHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.CreatePricePreferenceHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.PricePreferenceHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.PriceSetHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.pricing.application.model.read.CalculatePricesQuery;
import com.pricing.application.model.read.CalculatedPriceSetResult;
import com.pricing.application.model.read.GetPricePreferenceQuery;
import com.pricing.application.model.read.GetPriceSetQuery;
import com.pricing.application.model.write.CreatePricePreferenceCommand;
import com.pricing.application.model.write.CreatePriceSetCommand;
import com.pricing.application.model.write.CreatePriceSetResult;
import com.pricing.application.model.write.PricePreferenceResult;
import com.pricing.application.model.write.PriceSetResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class PriceSetHttpMapper {

    public CreatePriceSetCommand toCreatePriceSetCommand() {
        return new CreatePriceSetCommand();
    }

    @Mapping(target = "prices", expression = "java(java.util.List.of())")
    public abstract PriceSetHttpResponse toResponse(CreatePriceSetResult result);

    public abstract GetPriceSetQuery toGetPriceSetQuery(String priceSetId);

    public abstract PriceSetHttpResponse toResponse(PriceSetResult result);

    @Mapping(target = "attributes", expression = "java(request.attributes() != null ? request.attributes() : java.util.Map.of())")
    public abstract CalculatePricesQuery toCalculateQuery(CalculatePriceHttpRequest request);

    public abstract CalculatedPriceHttpResponse toCalculatedResponse(CalculatedPriceSetResult result);

    public abstract CreatePricePreferenceCommand toCreatePreferenceCommand(CreatePricePreferenceHttpRequest request);

    public abstract GetPricePreferenceQuery toGetPreferenceQuery(String preferenceId);

    public abstract PricePreferenceHttpResponse toPreferenceResponse(PricePreferenceResult result);
}
