package com.grab.service.sellerbff.internal.adapter.outbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.pricing.CalculatePriceHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.CalculatedPriceHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.CreatePriceListHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.CreatePricePreferenceHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.PriceListHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.PricePreferenceHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.PriceSetHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.VariantPriceSetLinkHttpResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort.CalculatePriceRecord;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort.CalculatedPriceOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort.CreatePriceListRecord;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort.CreatePricePreferenceRecord;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort.PriceListOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort.PricePreferenceOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort.PriceSetOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort.VariantPriceSetLinkOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class PricingHttpClientMapper {

    public abstract CreatePriceListHttpRequest toCreatePriceListRequest(CreatePriceListRecord record);

    public abstract PriceListOutboundResult toPriceListResult(PriceListHttpResponse response);

    public abstract List<PriceListOutboundResult> toPriceListResultList(List<PriceListHttpResponse> responses);

    public abstract PriceSetOutboundResult toPriceSetResult(PriceSetHttpResponse response);

    public abstract CalculatePriceHttpRequest toCalculateRequest(CalculatePriceRecord record);

    public abstract List<CalculatedPriceOutboundResult> toCalculatedResultList(List<CalculatedPriceHttpResponse> responses);

    public abstract CreatePricePreferenceHttpRequest toCreatePreferenceRequest(CreatePricePreferenceRecord record);

    public abstract PricePreferenceOutboundResult toPreferenceResult(PricePreferenceHttpResponse response);

    public abstract List<VariantPriceSetLinkOutboundResult> toVariantPriceSetLinkList(
            List<VariantPriceSetLinkHttpResponse> responses
    );
}
