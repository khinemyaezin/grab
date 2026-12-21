package com.grab.service.account.merchant.internal.config;

import com.grab.framework.id.IdGenerator;
import com.merchant.application.port.inbound.AcceptMerchantMemberInvitationUseCase;
import com.merchant.application.port.inbound.ActivateMerchantMemberFromInvitationUseCase;
import com.merchant.application.port.inbound.AutoApproveMerchantApplicationUseCase;
import com.merchant.application.port.inbound.ChangeMerchantLifecycleUseCase;
import com.merchant.application.port.inbound.ChangeMerchantMemberRoleUseCase;
import com.merchant.application.port.inbound.ChangeStorefrontLifecycleUseCase;
import com.merchant.application.port.inbound.CreateMerchantRoleUseCase;
import com.merchant.application.port.inbound.CreateStorefrontMediaUploadUseCase;
import com.merchant.application.port.inbound.CreateStorefrontUseCase;
import com.merchant.application.port.inbound.DeleteStorefrontMediaObjectsUseCase;
import com.merchant.application.port.inbound.GetC2CApplicationUseCase;
import com.merchant.application.port.inbound.GetBusinessMerchantApplicationUseCase;
import com.merchant.application.port.inbound.GetMerchantUseCase;
import com.merchant.application.port.inbound.GetStorefrontUseCase;
import com.merchant.application.port.inbound.InviteMerchantMemberUseCase;
import com.merchant.application.port.inbound.LinkDefaultStorefrontChannelUseCase;
import com.merchant.application.port.inbound.ListAssignableMerchantAuthoritiesUseCase;
import com.merchant.application.port.inbound.ListMerchantMembersUseCase;
import com.merchant.application.port.inbound.ListMerchantReviewQueueUseCase;
import com.merchant.application.port.inbound.ListMerchantRolesUseCase;
import com.merchant.application.port.inbound.ListMyPendingInvitationsUseCase;
import com.merchant.application.port.inbound.ListMyMerchantsUseCase;
import com.merchant.application.port.inbound.ListStorefrontsByMerchantUseCase;
import com.merchant.application.port.inbound.ProvisionDefaultStorefrontUseCase;
import com.merchant.application.port.inbound.ProvisionMerchantAdminUseCase;
import com.merchant.application.port.inbound.PurgeExpiredStorefrontSlugCooldownsUseCase;
import com.merchant.application.port.inbound.RemoveMerchantMemberUseCase;
import com.merchant.application.port.inbound.RemoveMerchantRoleUseCase;
import com.merchant.application.port.inbound.ResolveStorefrontBySlugUseCase;
import com.merchant.application.port.inbound.RevokeMerchantMemberAccessUseCase;
import com.merchant.application.port.inbound.StartMerchantApplicationUseCase;
import com.merchant.application.port.inbound.SubmitMerchantApplicationUseCase;
import com.merchant.application.port.inbound.SyncMerchantMemberRoleAccessUseCase;
import com.merchant.application.port.inbound.UpdateMerchantProfileUseCase;
import com.merchant.application.port.inbound.UpdateMerchantRoleUseCase;
import com.merchant.application.port.inbound.UpdateStorefrontProfileUseCase;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort;
import com.merchant.application.port.outbound.IdentityAccessManagementPort;
import com.merchant.application.port.outbound.IdentityRoleManagementPort;
import com.merchant.application.port.outbound.MerchantAccountQueryPort;
import com.merchant.application.port.outbound.MerchantMemberQueryPort;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.port.outbound.MerchantWebsiteChannelLookupPort;
import com.merchant.application.port.outbound.PrimaryMarketRegionPort;
import com.merchant.application.port.outbound.StorefrontMediaStoragePort;
import com.merchant.application.port.outbound.StorefrontQueryPort;
import com.merchant.application.port.outbound.StorefrontSlugCooldownMaintenancePort;
import com.merchant.application.service.AcceptMerchantMemberInvitationService;
import com.merchant.application.service.ActivateMerchantMemberFromInvitationService;
import com.merchant.application.service.AutoApproveMerchantApplicationService;
import com.merchant.application.service.ChangeMerchantLifecycleService;
import com.merchant.application.service.ChangeMerchantMemberRoleService;
import com.merchant.application.service.ChangeStorefrontLifecycleService;
import com.merchant.application.service.CreateMerchantRoleService;
import com.merchant.application.service.CreateStorefrontMediaUploadService;
import com.merchant.application.service.CreateStorefrontService;
import com.merchant.application.service.DeleteStorefrontMediaObjectsService;
import com.merchant.application.service.GetC2CApplicationService;
import com.merchant.application.service.GetBusinessMerchantApplicationService;
import com.merchant.application.service.GetMerchantService;
import com.merchant.application.service.GetStorefrontService;
import com.merchant.application.service.InviteMerchantMemberService;
import com.merchant.application.service.LinkDefaultStorefrontChannelService;
import com.merchant.application.service.ListAssignableMerchantAuthoritiesService;
import com.merchant.application.service.ListMerchantMembersService;
import com.merchant.application.service.ListMerchantReviewQueueService;
import com.merchant.application.service.ListMerchantRolesService;
import com.merchant.application.service.ListMyPendingInvitationsService;
import com.merchant.application.service.ListMyMerchantsService;
import com.merchant.application.service.ListStorefrontsByMerchantService;
import com.merchant.application.service.ProvisionDefaultStorefrontService;
import com.merchant.application.service.ProvisionMerchantAdminService;
import com.merchant.application.service.PurgeExpiredStorefrontSlugCooldownsService;
import com.merchant.application.service.RemoveMerchantMemberService;
import com.merchant.application.service.RemoveMerchantRoleService;
import com.merchant.application.service.ResolveStorefrontBySlugService;
import com.merchant.application.service.RevokeMerchantMemberAccessService;
import com.merchant.application.service.StartMerchantApplicationService;
import com.merchant.application.service.SubmitMerchantApplicationService;
import com.merchant.application.service.SyncMerchantMemberRoleAccessService;
import com.merchant.application.service.UpdateMerchantProfileService;
import com.merchant.application.service.UpdateMerchantRoleService;
import com.merchant.application.service.UpdateStorefrontProfileService;
import com.merchant.domain.policy.MerchantApprovalPolicy;
import com.merchant.domain.policy.MerchantRegistrationPolicy;
import com.merchant.domain.policy.StorefrontChannelBrandPolicy;
import com.merchant.domain.policy.StorefrontMediaPolicy;
import com.merchant.domain.policy.StorefrontOwnershipPolicy;
import com.merchant.domain.policy.StorefrontSlugPolicy;
import com.merchant.domain.policy.impl.SystemDefaultMerchantApprovalPolicy;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.port.outbound.StorefrontChannelBrandRepository;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.service.MerchantAuthorityDelegationService;
import com.merchant.domain.service.MerchantTeamGovernanceService;
import com.merchant.domain.service.StorefrontProvisioningService;
import com.merchant.domain.service.StorefrontSlugGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MerchantUseCaseConfig {

    @Bean
    public MerchantRegistrationPolicy merchantRegistrationPolicy() {
        return new MerchantRegistrationPolicy();
    }

    @Bean
    public MerchantApprovalPolicy merchantApprovalPolicy() {
        return new SystemDefaultMerchantApprovalPolicy();
    }

    @Bean
    public StorefrontSlugPolicy storefrontSlugPolicy() {
        return new StorefrontSlugPolicy();
    }

    @Bean
    public StorefrontMediaPolicy storefrontMediaPolicy() {
        return new StorefrontMediaPolicy();
    }

    @Bean
    public StorefrontOwnershipPolicy storefrontOwnershipPolicy() {
        return new StorefrontOwnershipPolicy();
    }

    @Bean
    public StorefrontSlugGenerator storefrontSlugGenerator(StorefrontSlugPolicy slugPolicy) {
        return new StorefrontSlugGenerator(slugPolicy);
    }

    @Bean
    public StorefrontChannelBrandPolicy storefrontChannelBrandPolicy() {
        return new StorefrontChannelBrandPolicy();
    }

    @Bean
    public StorefrontProvisioningService storefrontProvisioningService() {
        return new StorefrontProvisioningService();
    }

    @Bean
    public MerchantTeamGovernanceService merchantTeamGovernanceService() {
        return new MerchantTeamGovernanceService();
    }

    @Bean
    public AutoApproveMerchantApplicationUseCase autoApproveMerchantApplicationUseCase(
            MerchantAccountRepository merchants,
            MerchantApprovalPolicy approvalPolicy
    ) {
        return new AutoApproveMerchantApplicationService(merchants, approvalPolicy);
    }

    @Bean
    public ChangeMerchantLifecycleUseCase changeMerchantLifecycleUseCase(MerchantAccountRepository merchants) {
        return new ChangeMerchantLifecycleService(merchants);
    }

    @Bean
    public ChangeStorefrontLifecycleUseCase changeStorefrontLifecycleUseCase(
            MerchantAccountRepository merchants,
            StorefrontRepository storefronts,
            StorefrontChannelBrandRepository channelBrands,
            StorefrontProvisioningService provisioningService,
            StorefrontOwnershipPolicy ownershipPolicy
    ) {
        return new ChangeStorefrontLifecycleService(
                merchants,
                storefronts,
                channelBrands,
                provisioningService,
                ownershipPolicy
        );
    }

    @Bean
    public CreateStorefrontUseCase createStorefrontUseCase(
            MerchantAccountRepository merchants,
            StorefrontRepository storefronts,
            StorefrontProvisioningService provisioningService,
            StorefrontSlugPolicy slugPolicy,
            IdGenerator ids
    ) {
        return new CreateStorefrontService(merchants, storefronts, provisioningService, slugPolicy, ids);
    }

    @Bean
    public CreateStorefrontMediaUploadUseCase createStorefrontMediaUploadUseCase(
            StorefrontRepository storefronts,
            StorefrontMediaStoragePort mediaStorage,
            StorefrontOwnershipPolicy ownershipPolicy,
            StorefrontMediaPolicy mediaPolicy,
            IdGenerator ids
    ) {
        return new CreateStorefrontMediaUploadService(storefronts, mediaStorage, ownershipPolicy, mediaPolicy, ids);
    }

    @Bean
    public DeleteStorefrontMediaObjectsUseCase deleteStorefrontMediaObjectsUseCase(
            StorefrontMediaStoragePort mediaStorage
    ) {
        return new DeleteStorefrontMediaObjectsService(mediaStorage);
    }

    @Bean
    public ResolveStorefrontBySlugUseCase resolveStorefrontBySlugUseCase(StorefrontQueryPort storefrontQueryPort) {
        return new ResolveStorefrontBySlugService(storefrontQueryPort);
    }

    @Bean
    public PurgeExpiredStorefrontSlugCooldownsUseCase purgeExpiredStorefrontSlugCooldownsUseCase(
            StorefrontSlugCooldownMaintenancePort maintenancePort
    ) {
        return new PurgeExpiredStorefrontSlugCooldownsService(maintenancePort);
    }

    @Bean
    public ProvisionDefaultStorefrontUseCase provisionDefaultStorefrontUseCase(
            MerchantAccountRepository merchants,
            StorefrontRepository storefronts,
            StorefrontProvisioningService provisioningService,
            StorefrontSlugGenerator slugGenerator,
            IdGenerator ids
    ) {
        return new ProvisionDefaultStorefrontService(merchants, storefronts, provisioningService, slugGenerator, ids);
    }

    @Bean
    public LinkDefaultStorefrontChannelUseCase linkDefaultStorefrontChannelUseCase(
            StorefrontRepository storefronts,
            StorefrontChannelBrandRepository channelBrands,
            StorefrontChannelBrandPolicy brandPolicy,
            MerchantWebsiteChannelLookupPort websiteChannelLookup,
            IdGenerator idGenerator
    ) {
        return new LinkDefaultStorefrontChannelService(
                storefronts, channelBrands, brandPolicy, websiteChannelLookup, idGenerator);
    }

    @Bean
    public GetC2CApplicationUseCase getC2CApplicationUseCase(MerchantAccountQueryPort merchantAccountQueryPort) {
        return new GetC2CApplicationService(merchantAccountQueryPort);
    }

    @Bean
    public GetBusinessMerchantApplicationUseCase getBusinessMerchantApplicationUseCase(
            MerchantAccountQueryPort merchantAccountQueryPort
    ) {
        return new GetBusinessMerchantApplicationService(merchantAccountQueryPort);
    }

    @Bean
    public GetMerchantUseCase getMerchantUseCase(MerchantAccountQueryPort merchants) {
        return new GetMerchantService(merchants);
    }

    @Bean
    public GetStorefrontUseCase getStorefrontUseCase(StorefrontQueryPort storefrontQueryPort) {
        return new GetStorefrontService(storefrontQueryPort);
    }

    @Bean
    public ListMerchantReviewQueueUseCase listMerchantReviewQueueUseCase(MerchantAccountQueryPort merchants) {
        return new ListMerchantReviewQueueService(merchants);
    }

    @Bean
    public ListMyMerchantsUseCase listMyMerchantsUseCase(MerchantAccountQueryPort merchants) {
        return new ListMyMerchantsService(merchants);
    }

    @Bean
    public ListStorefrontsByMerchantUseCase listStorefrontsByMerchantUseCase(StorefrontQueryPort storefrontQueryPort) {
        return new ListStorefrontsByMerchantService(storefrontQueryPort);
    }

    @Bean
    public StartMerchantApplicationUseCase startMerchantApplicationUseCase(
            MerchantAccountRepository merchants,
            MerchantRegistrationPolicy registrationPolicy,
            IdGenerator ids,
            PrimaryMarketRegionPort primaryMarketRegionPort
    ) {
        return new StartMerchantApplicationService(merchants, registrationPolicy, ids, primaryMarketRegionPort);
    }

    @Bean
    public SubmitMerchantApplicationUseCase submitMerchantApplicationUseCase(
            MerchantAccountRepository merchants,
            MerchantRegistrationPolicy registrationPolicy
    ) {
        return new SubmitMerchantApplicationService(merchants, registrationPolicy);
    }

    @Bean
    public UpdateMerchantProfileUseCase updateMerchantProfileUseCase(
            MerchantAccountRepository merchants,
            MerchantRegistrationPolicy registrationPolicy
    ) {
        return new UpdateMerchantProfileService(merchants, registrationPolicy);
    }

    @Bean
    public UpdateStorefrontProfileUseCase updateStorefrontProfileUseCase(
            MerchantAccountRepository merchants,
            StorefrontRepository storefronts,
            StorefrontChannelBrandRepository channelBrands,
            StorefrontMediaStoragePort mediaStorage,
            StorefrontOwnershipPolicy ownershipPolicy,
            StorefrontSlugPolicy slugPolicy,
            StorefrontMediaPolicy mediaPolicy
    ) {
        return new UpdateStorefrontProfileService(
                merchants,
                storefronts,
                channelBrands,
                mediaStorage,
                ownershipPolicy,
                slugPolicy,
                mediaPolicy
        );
    }

    @Bean
    public InviteMerchantMemberUseCase inviteMerchantMemberUseCase(
            MerchantAccountRepository merchants,
            MerchantMemberRepository members,
            IdGenerator ids,
            MerchantUserDirectoryPort userDirectory,
            IdentityAccessInvitationPort invitationPort,
            MerchantTeamGovernanceService teamGovernance
    ) {
        return new InviteMerchantMemberService(merchants, members, ids, userDirectory, invitationPort, teamGovernance);
    }

    @Bean
    public AcceptMerchantMemberInvitationUseCase acceptMerchantMemberInvitationUseCase(
            MerchantAccountRepository merchants,
            MerchantMemberRepository members,
            IdentityAccessInvitationPort invitationPort,
            IdGenerator ids,
            MerchantUserDirectoryPort userDirectory
    ) {
        return new AcceptMerchantMemberInvitationService(merchants, members, invitationPort, ids, userDirectory);
    }

    @Bean
    public ActivateMerchantMemberFromInvitationUseCase activateMerchantMemberFromInvitationUseCase(
            MerchantMemberRepository members,
            IdGenerator ids
    ) {
        return new ActivateMerchantMemberFromInvitationService(members, ids);
    }

    @Bean
    public ChangeMerchantMemberRoleUseCase changeMerchantMemberRoleUseCase(
            MerchantAccountRepository merchants,
            MerchantMemberRepository members,
            MerchantTeamGovernanceService teamGovernance,
            MerchantRoleDirectoryPort roleDirectory,
            MerchantUserDirectoryPort userDirectory
    ) {
        return new ChangeMerchantMemberRoleService(merchants, members, teamGovernance, roleDirectory, userDirectory);
    }

    @Bean
    public RemoveMerchantMemberUseCase removeMerchantMemberUseCase(
            MerchantAccountRepository merchants,
            MerchantMemberRepository members,
            MerchantTeamGovernanceService teamGovernance,
            IdentityAccessInvitationPort invitationPort
    ) {
        return new RemoveMerchantMemberService(merchants, members, teamGovernance, invitationPort);
    }

    @Bean
    public ListMerchantMembersUseCase listMerchantMembersUseCase(
            MerchantMemberQueryPort memberQueryPort,
            MerchantUserDirectoryPort userDirectory,
            IdentityAccessInvitationPort invitationPort
    ) {
        return new ListMerchantMembersService(memberQueryPort, userDirectory, invitationPort);
    }

    @Bean
    public ListMyPendingInvitationsUseCase listMyPendingInvitationsUseCase(
            MerchantAccountQueryPort merchantAccountQueryPort,
            MerchantUserDirectoryPort userDirectory,
            IdentityAccessInvitationPort invitationPort
    ) {
        return new ListMyPendingInvitationsService(
                merchantAccountQueryPort,
                userDirectory,
                invitationPort
        );
    }

    @Bean
    public ProvisionMerchantAdminUseCase provisionMerchantAdminUseCase(
            MerchantMemberRepository members,
            IdGenerator ids,
            IdentityAccessManagementPort identityAccessManagementPort
    ) {
        return new ProvisionMerchantAdminService(members, ids, identityAccessManagementPort);
    }

    @Bean
    public SyncMerchantMemberRoleAccessUseCase syncMerchantMemberRoleAccessUseCase(
            IdentityAccessManagementPort identityAccessManagementPort
    ) {
        return new SyncMerchantMemberRoleAccessService(identityAccessManagementPort);
    }

    @Bean
    public RevokeMerchantMemberAccessUseCase revokeMerchantMemberAccessUseCase(
            IdentityAccessManagementPort identityAccessManagementPort
    ) {
        return new RevokeMerchantMemberAccessService(identityAccessManagementPort);
    }

    @Bean
    public MerchantAuthorityDelegationService merchantAuthorityDelegationService() {
        return new MerchantAuthorityDelegationService();
    }

    @Bean
    public ListMerchantRolesUseCase listMerchantRolesUseCase(
            MerchantAccountQueryPort merchantAccounts,
            IdentityRoleManagementPort roleManagement
    ) {
        return new ListMerchantRolesService(merchantAccounts, roleManagement);
    }

    @Bean
    public ListAssignableMerchantAuthoritiesUseCase listAssignableMerchantAuthoritiesUseCase(
            MerchantAccountQueryPort merchantAccounts,
            MerchantAuthorityDelegationService delegationService,
            IdentityRoleManagementPort roleManagement
    ) {
        return new ListAssignableMerchantAuthoritiesService(merchantAccounts, delegationService, roleManagement);
    }

    @Bean
    public CreateMerchantRoleUseCase createMerchantRoleUseCase(
            MerchantAccountRepository merchants,
            MerchantAuthorityDelegationService delegationService,
            IdentityRoleManagementPort roleManagement
    ) {
        return new CreateMerchantRoleService(merchants, delegationService, roleManagement);
    }

    @Bean
    public UpdateMerchantRoleUseCase updateMerchantRoleUseCase(
            MerchantAccountRepository merchants,
            MerchantAuthorityDelegationService delegationService,
            IdentityRoleManagementPort roleManagement
    ) {
        return new UpdateMerchantRoleService(merchants, delegationService, roleManagement);
    }

    @Bean
    public RemoveMerchantRoleUseCase removeMerchantRoleUseCase(
            MerchantAccountRepository merchants,
            IdentityRoleManagementPort roleManagement
    ) {
        return new RemoveMerchantRoleService(merchants, roleManagement);
    }
}

