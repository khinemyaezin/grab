package com.grab.service.channel.saleschannel.internal.adapter.inbound.http;

import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.service.channel.saleschannel.internal.security.SalesChannelScopeTargetResolver;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper.FindWebsiteChannelHttpMapper;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper.GetSalesChannelHttpMapper;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper.ListSalesChannelsHttpMapper;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper.ProvisionSalesChannelHttpMapper;
import com.grab.service.contract.http.channel.saleschannel.ProvisionChannelHttpResponse;
import com.grab.service.contract.http.channel.saleschannel.SalesChannelHttpResponse;
import com.saleschannel.application.model.read.FindWebsiteChannelByMerchantQuery;
import com.saleschannel.application.model.read.GetSalesChannelQuery;
import com.saleschannel.application.model.read.ListSalesChannelsQuery;
import com.saleschannel.application.model.read.SalesChannelResult;
import com.saleschannel.application.model.write.ProvisionMerchantWebsiteChannelCommand;
import com.saleschannel.application.model.write.ProvisionSalesChannelResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/internal/v1/sales-channels")
public class SalesChannelManagementHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final ProvisionSalesChannelHttpMapper provisionMapper;
    private final GetSalesChannelHttpMapper getChannelMapper;
    private final ListSalesChannelsHttpMapper listChannelsMapper;
    private final FindWebsiteChannelHttpMapper findWebsiteChannelMapper;

    public SalesChannelManagementHttpAdapter(
            @Qualifier("channelCommandBus") CommandBus commandBus,
            @Qualifier("channelQueryBus") QueryBus queryBus,
            ProvisionSalesChannelHttpMapper provisionMapper,
            GetSalesChannelHttpMapper getChannelMapper,
            ListSalesChannelsHttpMapper listChannelsMapper,
            FindWebsiteChannelHttpMapper findWebsiteChannelMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.provisionMapper = provisionMapper;
        this.getChannelMapper = getChannelMapper;
        this.listChannelsMapper = listChannelsMapper;
        this.findWebsiteChannelMapper = findWebsiteChannelMapper;
    }

    @GetMapping("/website")
    public ResponseEntity<SalesChannelHttpResponse> findWebsiteChannelByMerchant(
            @RequestParam String merchantId) {
        if (merchantId == null || merchantId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        FindWebsiteChannelByMerchantQuery query = findWebsiteChannelMapper.toQuery(merchantId);
        Optional<SalesChannelResult> resultOpt = queryBus.dispatch(query);
        if (resultOpt == null || resultOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        SalesChannelResult result = resultOpt.get();
        SalesChannelHttpResponse response = findWebsiteChannelMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/provision-website")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<ProvisionChannelHttpResponse> provisionMerchantWebsiteChannel(
            @RequestParam String merchantId,
            @RequestParam String countryCode) {
        ProvisionMerchantWebsiteChannelCommand command = provisionMapper.toCommand(merchantId, countryCode);
        ProvisionSalesChannelResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(provisionMapper.toResponse(result));
    }

    @GetMapping("/{salesChannelId}")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            resourceType = SalesChannelScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "salesChannelId"
    )
    public ResponseEntity<SalesChannelHttpResponse> findChannelById(
            @PathVariable String salesChannelId,
            @RequestParam(required = false) String merchantId) {
        GetSalesChannelQuery query = getChannelMapper.toQuery(salesChannelId, merchantId);
        try {
            SalesChannelResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(getChannelMapper.toResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @GetMapping
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<List<SalesChannelHttpResponse>> listChannels(
            @RequestParam(required = false) String merchantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        ListSalesChannelsQuery query = listChannelsMapper.toQuery(merchantId, page, size);
        Page<SalesChannelResult> pageResult = queryBus.dispatch(query);
        if (pageResult == null || pageResult.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(pageResult.map(listChannelsMapper::toResponse).getContent());
    }
}
