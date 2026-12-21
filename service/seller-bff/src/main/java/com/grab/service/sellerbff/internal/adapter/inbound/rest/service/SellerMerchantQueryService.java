package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantInvitationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantMemberResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthorityOptionResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StorefrontResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetMyMerchantApplicationMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetSellerMerchantMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetSellerStorefrontMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ListAssignableAuthoritiesMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ListMyPendingMerchantInvitationsMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ListMySellerMerchantsMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ListSellerMerchantMembersMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ListSellerRolesMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ListSellerStorefrontsMapper;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.GetMyMerchantApplicationQuery;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.GetSellerMerchantQuery;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.GetSellerStorefrontQuery;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListAssignableMerchantAuthoritiesQuery;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListMyPendingMerchantInvitationsQuery;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListMySellerMerchantsQuery;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListRolesQuery;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListSellerMerchantMembersQuery;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListSellerStorefrontsQuery;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.StorefrontOverviewResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.AuthorityOptionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantInvitationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantMemberOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.RolePageOutboundResult;
import com.grab.framework.cqrs.query.QueryBus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
public class SellerMerchantQueryService {

    private final QueryBus queryBus;
    private final GetMyMerchantApplicationMapper getApplicationMapper;
    private final GetSellerMerchantMapper getMerchantMapper;
    private final ListMySellerMerchantsMapper listMyMerchantsMapper;
    private final GetSellerStorefrontMapper getStorefrontMapper;
    private final ListSellerStorefrontsMapper listStorefrontsMapper;
    private final ListSellerMerchantMembersMapper listMembersMapper;
    private final ListMyPendingMerchantInvitationsMapper listMyInvitationsMapper;
    private final ListSellerRolesMapper listRolesMapper;
    private final ListAssignableAuthoritiesMapper listAuthoritiesMapper;

    public SellerMerchantQueryService(
            @Qualifier("sellerQueryBus") QueryBus queryBus,
            GetMyMerchantApplicationMapper getApplicationMapper,
            GetSellerMerchantMapper getMerchantMapper,
            ListMySellerMerchantsMapper listMyMerchantsMapper,
            GetSellerStorefrontMapper getStorefrontMapper,
            ListSellerStorefrontsMapper listStorefrontsMapper,
            ListSellerMerchantMembersMapper listMembersMapper,
            ListMyPendingMerchantInvitationsMapper listMyInvitationsMapper,
            ListSellerRolesMapper listRolesMapper,
            ListAssignableAuthoritiesMapper listAuthoritiesMapper
    ) {
        this.queryBus = queryBus;
        this.getApplicationMapper = getApplicationMapper;
        this.getMerchantMapper = getMerchantMapper;
        this.listMyMerchantsMapper = listMyMerchantsMapper;
        this.getStorefrontMapper = getStorefrontMapper;
        this.listStorefrontsMapper = listStorefrontsMapper;
        this.listMembersMapper = listMembersMapper;
        this.listMyInvitationsMapper = listMyInvitationsMapper;
        this.listRolesMapper = listRolesMapper;
        this.listAuthoritiesMapper = listAuthoritiesMapper;
    }

    public Optional<MerchantResponse> getMyApplication(String applicationIdStr) {
        GetMyMerchantApplicationQuery query = getApplicationMapper.toQuery(applicationIdStr);
        Optional<MerchantOutboundResult> res = queryBus.dispatch(query);
        return res.map(getApplicationMapper::toResponse);
    }

    public Optional<MerchantResponse> getMerchant(String merchantIdStr, String actorIdStr) {
        GetSellerMerchantQuery query = getMerchantMapper.toQuery(merchantIdStr, actorIdStr);
        Optional<MerchantOutboundResult> res = queryBus.dispatch(query);
        return res.map(getMerchantMapper::toResponse);
    }

    public List<MerchantResponse> listMyMerchants(String applicantUserIdStr) {
        ListMySellerMerchantsQuery query = listMyMerchantsMapper.toQuery(applicantUserIdStr);
        List<MerchantOutboundResult> results = queryBus.dispatch(query);
        return listMyMerchantsMapper.toResponse(results);
    }

    public Optional<StorefrontResponse> getStorefront(String merchantIdStr, String storefrontIdStr) {
        GetSellerStorefrontQuery query = getStorefrontMapper.toQuery(merchantIdStr, storefrontIdStr);
        Optional<StorefrontOverviewResult> res = queryBus.dispatch(query);
        return res.map(getStorefrontMapper::toResponse);
    }

    public List<StorefrontResponse> listStorefronts(String merchantIdStr) {
        ListSellerStorefrontsQuery query = listStorefrontsMapper.toQuery(merchantIdStr);
        List<StorefrontOverviewResult> results = queryBus.dispatch(query);
        return listStorefrontsMapper.toResponse(results);
    }

    public List<MerchantMemberResponse> listMembers(String merchantIdStr) {
        ListSellerMerchantMembersQuery query = listMembersMapper.toQuery(merchantIdStr);
        List<MerchantMemberOutboundResult> results = queryBus.dispatch(query);
        return listMembersMapper.toResponse(results);
    }

    public Optional<MerchantMemberResponse> getMember(String merchantIdStr, String memberIdStr) {
        if (memberIdStr == null || memberIdStr.isBlank()) {
            return Optional.empty();
        }
        return listMembers(merchantIdStr).stream()
                .filter(member -> memberIdStr.equals(member.memberId()))
                .findFirst();
    }

    public List<MerchantInvitationResponse> listMyPendingInvitations() {
        ListMyPendingMerchantInvitationsQuery query = listMyInvitationsMapper.toQuery();
        List<MerchantInvitationOutboundResult> results = queryBus.dispatch(query);
        return listMyInvitationsMapper.toResponse(results);
    }

    public Page<RoleResponse> listRoles(
            String merchantId, String name, int page, int size, String scopeKey, String scopeId
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        ListRolesQuery query = listRolesMapper.toQuery(merchantId, name, safePage, safeSize, scopeKey, scopeId);
        RolePageOutboundResult result = queryBus.dispatch(query);
        List<RoleResponse> content = result != null && result.content() != null
                ? listRolesMapper.toResponse(result.content())
                : Collections.emptyList();
        long totalElements = result != null ? result.totalElements() : content.size();
        PageRequest pageable = PageRequest.of(safePage, safeSize);
        return new PageImpl<>(content, pageable, totalElements);
    }

    public List<SellerAuthorityOptionResponse> listAssignableAuthorities(String merchantId) {
        ListAssignableMerchantAuthoritiesQuery query = listAuthoritiesMapper.toQuery(merchantId);
        List<AuthorityOptionOutboundResult> results = queryBus.dispatch(query);
        if (results == null) {
            return Collections.emptyList();
        }
        return listAuthoritiesMapper.toResponse(results);
    }
}
