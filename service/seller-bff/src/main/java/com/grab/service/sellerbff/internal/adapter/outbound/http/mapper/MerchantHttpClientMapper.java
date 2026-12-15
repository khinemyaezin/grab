package com.grab.service.sellerbff.internal.adapter.outbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.account.merchant.BusinessMerchantApplicationHttpResponse;
import com.grab.service.contract.http.account.merchant.C2CApplicationHttpResponse;
import com.grab.service.contract.http.account.merchant.CreateStorefrontHttpRequest;
import com.grab.service.contract.http.account.merchant.InviteMemberHttpRequest;
import com.grab.service.contract.http.account.merchant.MemberHttpResponse;
import com.grab.service.contract.http.account.merchant.MerchantHttpResponse;
import com.grab.service.contract.http.account.merchant.MerchantInvitationHttpResponse;
import com.grab.service.contract.http.account.merchant.StartMerchantHttpRequest;
import com.grab.service.contract.http.account.merchant.StorefrontHttpResponse;
import com.grab.service.contract.http.account.merchant.UpdateMerchantProfileHttpRequest;
import com.grab.service.contract.http.account.merchant.UpdateStorefrontHttpRequest;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.BusinessMerchantApplicationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.C2CApplicationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.CreateStorefrontRecord;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.InviteMemberRecord;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantInvitationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantMemberOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StartApplicationRecord;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.UpdateProfileRecord;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.UpdateStorefrontRecord;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class MerchantHttpClientMapper {

    @Mapping(target = "applicantUserId", source = "actorId")
    public abstract StartMerchantHttpRequest toStartRequest(StartApplicationRecord record);

    @Mapping(target = "applicantUserId", source = "actorId")
    public abstract UpdateMerchantProfileHttpRequest toUpdateProfileRequest(UpdateProfileRecord record);

    public abstract CreateStorefrontHttpRequest toCreateStorefrontRequest(CreateStorefrontRecord record);

    public abstract UpdateStorefrontHttpRequest toUpdateStorefrontRequest(UpdateStorefrontRecord record);

    public abstract InviteMemberHttpRequest toInviteMemberRequest(InviteMemberRecord record);

    public abstract MerchantOutboundResult toMerchantResult(MerchantHttpResponse response);

    public abstract List<MerchantOutboundResult> toMerchantResultList(List<MerchantHttpResponse> responses);

    public abstract StorefrontOutboundResult toStorefrontResult(StorefrontHttpResponse response);

    public abstract List<StorefrontOutboundResult> toStorefrontResultList(List<StorefrontHttpResponse> responses);

    public abstract MerchantMemberOutboundResult toMemberResult(MemberHttpResponse response);

    public abstract List<MerchantMemberOutboundResult> toMemberResultList(List<MemberHttpResponse> responses);

    public abstract List<MerchantInvitationOutboundResult> toInvitationResultList(
            List<MerchantInvitationHttpResponse> responses
    );

    public abstract C2CApplicationOutboundResult toC2CResult(C2CApplicationHttpResponse response);

    public abstract BusinessMerchantApplicationOutboundResult toBusinessResult(BusinessMerchantApplicationHttpResponse response);
}
