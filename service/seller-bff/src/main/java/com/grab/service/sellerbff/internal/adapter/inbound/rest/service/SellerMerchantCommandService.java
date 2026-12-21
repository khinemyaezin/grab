package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.AcceptMerchantInvitationRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateRoleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateStorefrontMediaUploadRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateStorefrontRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.InviteMemberRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.StartMerchantApplicationRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.StorefrontLifecycleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateMemberRoleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateMerchantProfileRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateRoleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateStorefrontRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantMemberResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StorefrontMediaUploadResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StorefrontResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.AcceptSellerMerchantInvitationByTokenMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.AcceptSellerMerchantInvitationMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ActivateSellerStorefrontMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.CloseSellerStorefrontMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.CreateSellerRoleMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.CreateSellerStorefrontMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.CreateSellerStorefrontMediaUploadMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.InviteSellerMerchantMemberMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ReactivateSellerStorefrontMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.RemoveSellerMerchantMemberMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.RemoveSellerRoleMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.StartSellerMerchantApplicationMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.SubmitSellerMerchantApplicationMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.SuspendSellerStorefrontMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.UpdateSellerMerchantMemberRoleMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.UpdateSellerMerchantProfileMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.UpdateSellerRoleMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.UpdateSellerStorefrontMapper;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.AcceptSellerMerchantInvitationByTokenCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.AcceptSellerMerchantInvitationCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.ActivateSellerStorefrontCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.CloseSellerStorefrontCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.CreateRoleCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.CreateSellerStorefrontCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.CreateSellerStorefrontMediaUploadCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.InviteSellerMerchantMemberCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.ReactivateSellerStorefrontCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.RemoveRoleCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.RemoveSellerMerchantMemberCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.StartSellerMerchantApplicationCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.SubmitSellerMerchantApplicationCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.SuspendSellerStorefrontCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.UpdateRoleCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.UpdateSellerMerchantMemberRoleCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.UpdateSellerMerchantProfileCommand;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.UpdateSellerStorefrontCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantMemberOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.RoleOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontMediaUploadOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import com.grab.framework.cqrs.command.CommandBus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class SellerMerchantCommandService {

    private final CommandBus commandBus;
    private final StartSellerMerchantApplicationMapper startApplicationMapper;
    private final SubmitSellerMerchantApplicationMapper submitApplicationMapper;
    private final UpdateSellerMerchantProfileMapper updateProfileMapper;
    private final CreateSellerStorefrontMapper createStorefrontMapper;
    private final UpdateSellerStorefrontMapper updateStorefrontMapper;
    private final CreateSellerStorefrontMediaUploadMapper createStorefrontMediaUploadMapper;
    private final ActivateSellerStorefrontMapper activateStorefrontMapper;
    private final SuspendSellerStorefrontMapper suspendStorefrontMapper;
    private final ReactivateSellerStorefrontMapper reactivateStorefrontMapper;
    private final CloseSellerStorefrontMapper closeStorefrontMapper;
    private final InviteSellerMerchantMemberMapper inviteMemberMapper;
    private final AcceptSellerMerchantInvitationMapper acceptInvitationMapper;
    private final AcceptSellerMerchantInvitationByTokenMapper acceptInvitationByTokenMapper;
    private final UpdateSellerMerchantMemberRoleMapper updateMemberRoleMapper;
    private final RemoveSellerMerchantMemberMapper removeMemberMapper;
    private final CreateSellerRoleMapper createRoleMapper;
    private final UpdateSellerRoleMapper updateRoleMapper;
    private final RemoveSellerRoleMapper removeRoleMapper;

    public SellerMerchantCommandService(
            @Qualifier("sellerCommandBus") CommandBus commandBus,
            StartSellerMerchantApplicationMapper startApplicationMapper,
            SubmitSellerMerchantApplicationMapper submitApplicationMapper,
            UpdateSellerMerchantProfileMapper updateProfileMapper,
            CreateSellerStorefrontMapper createStorefrontMapper,
            UpdateSellerStorefrontMapper updateStorefrontMapper,
            CreateSellerStorefrontMediaUploadMapper createStorefrontMediaUploadMapper,
            ActivateSellerStorefrontMapper activateStorefrontMapper,
            SuspendSellerStorefrontMapper suspendStorefrontMapper,
            ReactivateSellerStorefrontMapper reactivateStorefrontMapper,
            CloseSellerStorefrontMapper closeStorefrontMapper,
            InviteSellerMerchantMemberMapper inviteMemberMapper,
            AcceptSellerMerchantInvitationMapper acceptInvitationMapper,
            AcceptSellerMerchantInvitationByTokenMapper acceptInvitationByTokenMapper,
            UpdateSellerMerchantMemberRoleMapper updateMemberRoleMapper,
            RemoveSellerMerchantMemberMapper removeMemberMapper,
            CreateSellerRoleMapper createRoleMapper,
            UpdateSellerRoleMapper updateRoleMapper,
            RemoveSellerRoleMapper removeRoleMapper
    ) {
        this.commandBus = commandBus;
        this.startApplicationMapper = startApplicationMapper;
        this.submitApplicationMapper = submitApplicationMapper;
        this.updateProfileMapper = updateProfileMapper;
        this.createStorefrontMapper = createStorefrontMapper;
        this.updateStorefrontMapper = updateStorefrontMapper;
        this.createStorefrontMediaUploadMapper = createStorefrontMediaUploadMapper;
        this.activateStorefrontMapper = activateStorefrontMapper;
        this.suspendStorefrontMapper = suspendStorefrontMapper;
        this.reactivateStorefrontMapper = reactivateStorefrontMapper;
        this.closeStorefrontMapper = closeStorefrontMapper;
        this.inviteMemberMapper = inviteMemberMapper;
        this.acceptInvitationMapper = acceptInvitationMapper;
        this.acceptInvitationByTokenMapper = acceptInvitationByTokenMapper;
        this.updateMemberRoleMapper = updateMemberRoleMapper;
        this.removeMemberMapper = removeMemberMapper;
        this.createRoleMapper = createRoleMapper;
        this.updateRoleMapper = updateRoleMapper;
        this.removeRoleMapper = removeRoleMapper;
    }

    public MerchantResponse startApplication(String applicantUserIdStr, StartMerchantApplicationRequest request) {
        StartSellerMerchantApplicationCommand cmd = startApplicationMapper.toCommand(applicantUserIdStr, request);
        MerchantOutboundResult result = commandBus.dispatch(cmd);
        return startApplicationMapper.toResponse(result);
    }

    public MerchantResponse submitApplication(String merchantIdStr, String applicantUserIdStr) {
        SubmitSellerMerchantApplicationCommand cmd = submitApplicationMapper.toCommand(merchantIdStr, applicantUserIdStr);
        MerchantOutboundResult result = commandBus.dispatch(cmd);
        return submitApplicationMapper.toResponse(result);
    }

    public MerchantResponse updateProfile(String merchantIdStr, String actorIdStr, UpdateMerchantProfileRequest request) {
        UpdateSellerMerchantProfileCommand cmd = updateProfileMapper.toCommand(merchantIdStr, actorIdStr, request);
        MerchantOutboundResult result = commandBus.dispatch(cmd);
        return updateProfileMapper.toResponse(result);
    }

    public StorefrontResponse createStorefront(String merchantIdStr, CreateStorefrontRequest request) {
        CreateSellerStorefrontCommand cmd = createStorefrontMapper.toCommand(merchantIdStr, request);
        StorefrontOutboundResult result = commandBus.dispatch(cmd);
        return createStorefrontMapper.toResponse(result);
    }

    public StorefrontResponse updateStorefront(String merchantIdStr, String storefrontIdStr, UpdateStorefrontRequest request) {
        UpdateSellerStorefrontCommand cmd = updateStorefrontMapper.toCommand(merchantIdStr, storefrontIdStr, request);
        StorefrontOutboundResult result = commandBus.dispatch(cmd);
        return updateStorefrontMapper.toResponse(result);
    }

    public StorefrontMediaUploadResponse createStorefrontMediaUpload(
            String merchantIdStr,
            String storefrontIdStr,
            CreateStorefrontMediaUploadRequest request
    ) {
        CreateSellerStorefrontMediaUploadCommand cmd =
                createStorefrontMediaUploadMapper.toCommand(merchantIdStr, storefrontIdStr, request);
        StorefrontMediaUploadOutboundResult result = commandBus.dispatch(cmd);
        return createStorefrontMediaUploadMapper.toResponse(result);
    }

    public StorefrontResponse activateStorefront(String merchantIdStr, String storefrontIdStr) {
        ActivateSellerStorefrontCommand cmd = activateStorefrontMapper.toCommand(merchantIdStr, storefrontIdStr);
        StorefrontOutboundResult result = commandBus.dispatch(cmd);
        return activateStorefrontMapper.toResponse(result);
    }

    public StorefrontResponse suspendStorefront(
            String merchantIdStr,
            String storefrontIdStr,
            StorefrontLifecycleRequest request
    ) {
        SuspendSellerStorefrontCommand cmd = suspendStorefrontMapper.toCommand(merchantIdStr, storefrontIdStr, request);
        StorefrontOutboundResult result = commandBus.dispatch(cmd);
        return suspendStorefrontMapper.toResponse(result);
    }

    public StorefrontResponse reactivateStorefront(String merchantIdStr, String storefrontIdStr) {
        ReactivateSellerStorefrontCommand cmd = reactivateStorefrontMapper.toCommand(merchantIdStr, storefrontIdStr);
        StorefrontOutboundResult result = commandBus.dispatch(cmd);
        return reactivateStorefrontMapper.toResponse(result);
    }

    public StorefrontResponse closeStorefront(
            String merchantIdStr,
            String storefrontIdStr,
            StorefrontLifecycleRequest request
    ) {
        CloseSellerStorefrontCommand cmd = closeStorefrontMapper.toCommand(merchantIdStr, storefrontIdStr, request);
        StorefrontOutboundResult result = commandBus.dispatch(cmd);
        return closeStorefrontMapper.toResponse(result);
    }

    public MerchantMemberResponse inviteMember(
            String merchantIdStr,
            String actorIdStr,
            String scopeKey,
            String scopeId,
            InviteMemberRequest request
    ) {
        InviteSellerMerchantMemberCommand cmd = inviteMemberMapper.toCommand(
                merchantIdStr, actorIdStr, scopeKey, scopeId, request
        );
        MerchantMemberOutboundResult result = commandBus.dispatch(cmd);
        return inviteMemberMapper.toResponse(result);
    }

    public MerchantMemberResponse acceptInvitation(String merchantIdStr, String memberIdStr, String actorUserIdStr) {
        AcceptSellerMerchantInvitationCommand cmd = acceptInvitationMapper.toCommand(merchantIdStr, memberIdStr, actorUserIdStr);
        MerchantMemberOutboundResult result = commandBus.dispatch(cmd);
        return acceptInvitationMapper.toResponse(result);
    }

    public MerchantMemberResponse acceptInvitationByToken(AcceptMerchantInvitationRequest request) {
        AcceptSellerMerchantInvitationByTokenCommand cmd = acceptInvitationByTokenMapper.toCommand(request);
        MerchantMemberOutboundResult result = commandBus.dispatch(cmd);
        return acceptInvitationByTokenMapper.toResponse(result);
    }

    public MerchantMemberResponse updateMemberRole(String merchantIdStr, String memberIdStr, String actorIdStr, UpdateMemberRoleRequest request) {
        UpdateSellerMerchantMemberRoleCommand cmd = updateMemberRoleMapper.toCommand(merchantIdStr, memberIdStr, actorIdStr, request);
        MerchantMemberOutboundResult result = commandBus.dispatch(cmd);
        return updateMemberRoleMapper.toResponse(result);
    }

    public void removeMember(String merchantIdStr, String memberIdStr, String actorIdStr) {
        RemoveSellerMerchantMemberCommand cmd = removeMemberMapper.toCommand(merchantIdStr, memberIdStr, actorIdStr);
        commandBus.dispatch(cmd);
    }

    public RoleResponse createRole(String merchantId, CreateRoleRequest request, String scopeKey, String scopeId) {
        CreateRoleCommand command = createRoleMapper.toCommand(merchantId, request, scopeKey, scopeId);
        RoleOutboundResult result = commandBus.dispatch(command);
        return createRoleMapper.toResponse(result);
    }

    public RoleResponse updateRole(
            String merchantId, String roleCode, UpdateRoleRequest request, String scopeKey, String scopeId
    ) {
        UpdateRoleCommand command = updateRoleMapper.toCommand(merchantId, roleCode, request, scopeKey, scopeId);
        RoleOutboundResult result = commandBus.dispatch(command);
        return updateRoleMapper.toResponse(result);
    }

    public void removeRole(String merchantId, String roleCode, String scopeKey, String scopeId) {
        RemoveRoleCommand command = removeRoleMapper.toCommand(merchantId, roleCode, scopeKey, scopeId);
        commandBus.dispatch(command);
    }
}
