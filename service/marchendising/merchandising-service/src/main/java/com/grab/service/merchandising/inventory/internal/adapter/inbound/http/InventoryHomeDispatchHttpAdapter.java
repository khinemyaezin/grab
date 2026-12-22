package com.grab.service.merchandising.inventory.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.security.core.scope.RequireScope;
import com.grab.service.contract.http.merchandising.inventory.EnsureHomeDispatchHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.HomeDispatchLocationHttpResponse;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.EnsureHomeDispatchHttpMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.EnsureHomeDispatchRouteHttpMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.GetHomeDispatchReadinessHttpMapper;
import com.inventory.application.model.read.GetHomeDispatchReadinessQuery;
import com.inventory.application.model.read.HomeDispatchReadinessResult;
import com.inventory.application.model.write.EnsureHomeDispatchChannelRouteCommand;
import com.inventory.application.model.write.HomeDispatchResult;
import com.inventory.application.model.write.ProvisionHomeDispatchLocationCommand;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/internal/v1/inventory/facilities/home-dispatch")
public class InventoryHomeDispatchHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final EnsureHomeDispatchHttpMapper ensureMapper;
    private final EnsureHomeDispatchRouteHttpMapper ensureRouteMapper;
    private final GetHomeDispatchReadinessHttpMapper readinessMapper;

    public InventoryHomeDispatchHttpAdapter(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            EnsureHomeDispatchHttpMapper ensureMapper,
            EnsureHomeDispatchRouteHttpMapper ensureRouteMapper,
            GetHomeDispatchReadinessHttpMapper readinessMapper
    ) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.ensureMapper = ensureMapper;
        this.ensureRouteMapper = ensureRouteMapper;
        this.readinessMapper = readinessMapper;
    }

    @GetMapping
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<HomeDispatchLocationHttpResponse> getHomeDispatch(
            @RequestParam String merchantId,
            @RequestParam(required = false) String websiteSalesChannelId
    ) {
        GetHomeDispatchReadinessQuery query = readinessMapper.toQuery(merchantId, websiteSalesChannelId);
        Optional<HomeDispatchReadinessResult> resultOpt = queryBus.dispatch(query);
        if (resultOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        HomeDispatchLocationHttpResponse response = readinessMapper.toResponse(resultOpt.get());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/ensure")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "request.merchantId")
    public ResponseEntity<HomeDispatchLocationHttpResponse> ensureHomeDispatch(
            @RequestBody EnsureHomeDispatchHttpRequest request
    ) {
        ProvisionHomeDispatchLocationCommand provisionCommand = ensureMapper.toCommand(request);
        HomeDispatchResult provisioned = commandBus.dispatch(provisionCommand);
        String channelId = request.websiteSalesChannelId();
        if (channelId != null && !channelId.isBlank()) {
            EnsureHomeDispatchChannelRouteCommand routeCommand = ensureRouteMapper.toCommand(request);
            HomeDispatchResult routed = commandBus.dispatch(routeCommand);
            if (routed != null) {
                HomeDispatchLocationHttpResponse response = ensureRouteMapper.toResponse(routed);
                return ResponseEntity.ok(response);
            }
        }
        HomeDispatchLocationHttpResponse response = ensureMapper.toResponse(provisioned);
        return ResponseEntity.ok(response);
    }
}
