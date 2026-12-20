package com.grab.service.account.merchant.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.CreateMerchantRoleHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListAssignableMerchantAuthoritiesHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListMerchantRolesHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.RemoveMerchantRoleHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.UpdateMerchantRoleHttpMapper;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.grab.service.contract.http.account.identity.RolePageHttpResponse;
import com.grab.service.contract.http.account.merchant.CreateMerchantRoleHttpRequest;
import com.grab.service.contract.http.account.merchant.UpdateMerchantRoleHttpRequest;
import com.merchant.application.model.read.ListMerchantRolesQuery;
import com.merchant.application.model.write.CreateMerchantRoleCommand;
import com.merchant.application.model.write.MerchantRoleResult;
import com.merchant.application.model.write.RemoveMerchantRoleCommand;
import com.merchant.application.model.write.UpdateMerchantRoleCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MerchantRoleHttpAdapterTest {

    private CommandBus commandBus;
    private QueryBus queryBus;
    private MerchantRoleHttpAdapter adapter;
    private AuthenticatedActor actor;

    @BeforeEach
    void setUp() {
        commandBus = mock(CommandBus.class);
        queryBus = mock(QueryBus.class);

        ListMerchantRolesHttpMapper listMapper = new ListMerchantRolesHttpMapper() {
            @Override
            public ListMerchantRolesQuery toQuery(
                    String merchantId, String name, String code, String kind,
                    Boolean active, Boolean assignable, String authorityCode, Pageable pageable,
                    String scopeKey, String scopeId
            ) {
                Id id = new CommonId(merchantId);
                return new ListMerchantRolesQuery(
                        id, name, code, kind, active, assignable, authorityCode, pageable, scopeKey, scopeId
                );
            }

            @Override
            public RoleItemHttpResponse toResponse(MerchantRoleResult result) {
                return toHttpResponse(result);
            }
        };
        CreateMerchantRoleHttpMapper createMapper = new CreateMerchantRoleHttpMapper() {
            @Override
            public CreateMerchantRoleCommand toCommand(
                    String merchantId, CreateMerchantRoleHttpRequest request, Set<String> actorAuthorities,
                    String scopeKey, String scopeId
            ) {
                Id id = new CommonId(merchantId);
                return new CreateMerchantRoleCommand(
                        id, request.roleCode(), request.name(), request.description(),
                        request.authorityCodes(), actorAuthorities, scopeKey, scopeId
                );
            }

            @Override
            public RoleItemHttpResponse toResponse(MerchantRoleResult result) {
                return toHttpResponse(result);
            }
        };
        UpdateMerchantRoleHttpMapper updateMapper = new UpdateMerchantRoleHttpMapper() {
            @Override
            public UpdateMerchantRoleCommand toCommand(
                    String merchantId, String roleCode, UpdateMerchantRoleHttpRequest request, Set<String> actorAuthorities,
                    String scopeKey, String scopeId
            ) {
                Id id = new CommonId(merchantId);
                return new UpdateMerchantRoleCommand(
                        id, roleCode, request.name(), request.description(),
                        request.active(), request.authorityCodes(), actorAuthorities, scopeKey, scopeId
                );
            }

            @Override
            public RoleItemHttpResponse toResponse(MerchantRoleResult result) {
                return toHttpResponse(result);
            }
        };
        RemoveMerchantRoleHttpMapper removeMapper = new RemoveMerchantRoleHttpMapper() {
            @Override
            public RemoveMerchantRoleCommand toCommand(
                    String merchantId, String roleCode, String scopeKey, String scopeId
            ) {
                Id id = new CommonId(merchantId);
                return new RemoveMerchantRoleCommand(id, roleCode, scopeKey, scopeId);
            }
        };
        ListAssignableMerchantAuthoritiesHttpMapper assignableMapper =
                mock(ListAssignableMerchantAuthoritiesHttpMapper.class);

        adapter = new MerchantRoleHttpAdapter(
                commandBus,
                queryBus,
                listMapper,
                assignableMapper,
                createMapper,
                updateMapper,
                removeMapper
        );
        AccessContext context = new AccessContext("assign-1", "merchant.account", "mer-1");
        actor = new AuthenticatedActor(
                "user-1", "issuer", "sub-1", "owner@store.test",
                Set.of("MERCHANT_ADMIN"), Set.of("CATALOG_READ", "ROLE_WRITE"), context, 1L
        );
    }

    @Test
    void listRoles_validRequest_dispatchesMerchantScopedPageableQuery() {
        MerchantRoleResult role = new MerchantRoleResult(
                "CASHIER", "Cashier", "Desk", "CUSTOM", true, true,
                Set.of("CATALOG_READ"), "merchant.account", "mer-1"
        );
        Page<MerchantRoleResult> page = new PageImpl<>(List.of(role), PageRequest.of(0, 10), 1);
        when(queryBus.dispatch(any(ListMerchantRolesQuery.class))).thenReturn(page);

        ResponseEntity<RolePageHttpResponse> response = adapter.listRoles(
                "mer-1", "cash", null, "CUSTOM", true, true, "CATALOG_READ", 0, 10,
                "spoofed.scope", "mer-other", actor
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().content()).extracting(RoleItemHttpResponse::code).containsExactly("CASHIER");

        ArgumentCaptor<ListMerchantRolesQuery> captor = ArgumentCaptor.forClass(ListMerchantRolesQuery.class);
        verify(queryBus).dispatch(captor.capture());
        ListMerchantRolesQuery dispatched = captor.getValue();
        assertThat(dispatched.merchantId().getValue()).isEqualTo("mer-1");
        assertThat(dispatched.scopeKey()).isEqualTo("merchant.account");
        assertThat(dispatched.scopeId()).isEqualTo("mer-1");
        assertThat(dispatched.pageable()).isEqualTo(PageRequest.of(0, 10));
    }

    @Test
    void createUpdateRemoveRole_validRequests_dispatchCommandsWithActorAccessContextScope() {
        MerchantRoleResult created = new MerchantRoleResult(
                "CASHIER", "Cashier", "Desk", "CUSTOM", true, true,
                Set.of("CATALOG_READ"), "merchant.account", "mer-1"
        );
        when(commandBus.dispatch(any(CreateMerchantRoleCommand.class))).thenReturn(created);
        when(commandBus.dispatch(any(UpdateMerchantRoleCommand.class))).thenReturn(created);

        CreateMerchantRoleHttpRequest createReq = new CreateMerchantRoleHttpRequest(
                "CASHIER", "Cashier", "Desk", Set.of("CATALOG_READ"), "spoofed.scope", "mer-other"
        );
        ResponseEntity<RoleItemHttpResponse> createResp = adapter.createRole("mer-1", createReq, actor);
        assertThat(createResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        ArgumentCaptor<CreateMerchantRoleCommand> createCaptor = ArgumentCaptor.forClass(CreateMerchantRoleCommand.class);
        verify(commandBus).dispatch(createCaptor.capture());
        assertThat(createCaptor.getValue().scopeKey()).isEqualTo("merchant.account");
        assertThat(createCaptor.getValue().scopeId()).isEqualTo("mer-1");

        UpdateMerchantRoleHttpRequest updateReq = new UpdateMerchantRoleHttpRequest(
                "Senior Cashier", "Updated", true, Set.of("CATALOG_READ"), "spoofed.scope", "mer-other"
        );
        ResponseEntity<RoleItemHttpResponse> updateResp = adapter.updateRole("mer-1", "CASHIER", updateReq, actor);
        assertThat(updateResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        ArgumentCaptor<UpdateMerchantRoleCommand> updateCaptor = ArgumentCaptor.forClass(UpdateMerchantRoleCommand.class);
        verify(commandBus).dispatch(updateCaptor.capture());
        assertThat(updateCaptor.getValue().scopeKey()).isEqualTo("merchant.account");
        assertThat(updateCaptor.getValue().scopeId()).isEqualTo("mer-1");

        ResponseEntity<Void> removeResp = adapter.removeRole("mer-1", "CASHIER", "spoofed.scope", "mer-other", actor);
        assertThat(removeResp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        ArgumentCaptor<RemoveMerchantRoleCommand> removeCaptor = ArgumentCaptor.forClass(RemoveMerchantRoleCommand.class);
        verify(commandBus).dispatch(removeCaptor.capture());
        assertThat(removeCaptor.getValue().scopeKey()).isEqualTo("merchant.account");
        assertThat(removeCaptor.getValue().scopeId()).isEqualTo("mer-1");
    }

    private static RoleItemHttpResponse toHttpResponse(MerchantRoleResult result) {
        return new RoleItemHttpResponse(
                result.code(),
                result.name(),
                result.description(),
                result.kind(),
                result.active(),
                result.assignable(),
                result.authorities()
        );
    }
}
