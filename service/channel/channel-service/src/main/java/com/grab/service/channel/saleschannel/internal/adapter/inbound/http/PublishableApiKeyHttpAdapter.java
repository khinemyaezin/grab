package com.grab.service.channel.saleschannel.internal.adapter.inbound.http;

import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.channel.saleschannel.internal.security.SalesChannelScopeTargetResolver;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper.CreatePublishableKeyHttpMapper;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper.ResolvePublishableKeyHttpMapper;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper.RevokePublishableKeyHttpMapper;
import com.grab.service.contract.http.channel.saleschannel.CreatePublishableKeyHttpRequest;
import com.grab.service.contract.http.channel.saleschannel.KeyResolutionHttpResponse;
import com.grab.service.contract.http.channel.saleschannel.PublishableKeyHttpResponse;
import com.saleschannel.application.model.read.ResolvePublishableKeyQuery;
import com.saleschannel.application.model.read.ResolvedPublishableKeyView;
import com.saleschannel.application.model.write.CreatePublishableKeyCommand;
import com.saleschannel.application.model.write.CreatePublishableKeyResult;
import com.saleschannel.application.model.write.RevokePublishableKeyCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/internal/v1/sales-channels")
public class PublishableApiKeyHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final CreatePublishableKeyHttpMapper createKeyMapper;
    private final RevokePublishableKeyHttpMapper revokeKeyMapper;
    private final ResolvePublishableKeyHttpMapper resolveKeyMapper;

    public PublishableApiKeyHttpAdapter(
            @Qualifier("channelCommandBus") CommandBus commandBus,
            @Qualifier("channelQueryBus") QueryBus queryBus,
            CreatePublishableKeyHttpMapper createKeyMapper,
            RevokePublishableKeyHttpMapper revokeKeyMapper,
            ResolvePublishableKeyHttpMapper resolveKeyMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.createKeyMapper = createKeyMapper;
        this.revokeKeyMapper = revokeKeyMapper;
        this.resolveKeyMapper = resolveKeyMapper;
    }

    @PostMapping("/{salesChannelId}/keys")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            resourceType = SalesChannelScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "salesChannelId"
    )
    public ResponseEntity<PublishableKeyHttpResponse> createPublishableKey(
            @PathVariable String salesChannelId,
            @RequestBody CreatePublishableKeyHttpRequest request) {
        CreatePublishableKeyHttpRequest normalized = new CreatePublishableKeyHttpRequest(
                salesChannelId, request.label()
        );
        CreatePublishableKeyCommand command = createKeyMapper.toCommand(normalized);
        CreatePublishableKeyResult result = commandBus.dispatch(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(createKeyMapper.toResponse(result));
    }

    @DeleteMapping("/{salesChannelId}/keys/{keyId}")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            resourceType = SalesChannelScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "salesChannelId"
    )
    public ResponseEntity<Void> revokePublishableKey(
            @PathVariable String salesChannelId,
            @PathVariable String keyId) {
        RevokePublishableKeyCommand command = revokeKeyMapper.toCommand(salesChannelId, keyId);
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/keys/resolve")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY)
    public ResponseEntity<KeyResolutionHttpResponse> resolveKey(@RequestParam String rawToken) {
        ResolvePublishableKeyQuery query = resolveKeyMapper.toQuery(rawToken);
        Optional<ResolvedPublishableKeyView> key = queryBus.dispatch(query);
        return key.map(resolveKeyMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
