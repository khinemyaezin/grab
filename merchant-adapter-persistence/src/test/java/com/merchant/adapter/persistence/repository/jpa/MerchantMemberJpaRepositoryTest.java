package com.merchant.adapter.persistence.repository.jpa;

import com.merchant.adapter.persistence.entity.MerchantAccountEntity;
import com.merchant.adapter.persistence.entity.MerchantMemberEntity;
import com.merchant.adapter.persistence.repository.jpa.config.RepositoryTestConfig;
import com.merchant.application.model.read.MerchantInvitationView;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.enums.MerchantStatus;
import com.merchant.domain.enums.MerchantType;
import jakarta.persistence.EntityManager;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MerchantMemberJpaRepositoryTest extends RepositoryTestConfig {

    @Autowired
    private MerchantMemberJpaRepository repository;

    @Autowired
    private MerchantAccountJpaRepository merchantRepository;

    @Autowired
    private EntityManager entityManager;

    private final Instant now = Instant.parse("2026-09-23T10:00:00Z");

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        repository.save(member("mem-1", "mer-1", "usr-1", "MERCHANT_ADMIN", MemberStatus.ACTIVE));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void findByMerchantIdAndUserId_shouldReturnMember() {
        Optional<MerchantMemberEntity> result = repository.findByMerchantIdAndUserId("mer-1", "usr-1");

        assertThat(result).isPresent();
        assertThat(result.get().getRole()).isEqualTo("MERCHANT_ADMIN");
        assertThat(result.get().getStatus()).isEqualTo(MemberStatus.ACTIVE);
    }

    @Test
    void countByMerchantIdAndRoleAndStatus_shouldReturnAccurateCount() {
        long count = repository.countByMerchantIdAndRoleAndStatus("mer-1", "MERCHANT_ADMIN", MemberStatus.ACTIVE);
        assertThat(count).isEqualTo(1L);

        long nonExistent = repository.countByMerchantIdAndRoleAndStatus("mer-1", "OPERATOR", MemberStatus.ACTIVE);
        assertThat(nonExistent).isEqualTo(0L);
    }

    @Test
    void save_withDuplicateMerchantIdAndUserId_shouldFail() {
        assertThrows(ConstraintViolationException.class, () ->
                repository.saveAndFlush(member("mem-2", "mer-1", "usr-1", "OPERATOR", MemberStatus.INVITED)));
    }

    @Test
    void existsByMerchantIdAndUserIdAndStatusIn_ignoresRemovedMembership() {
        repository.saveAndFlush(member("mem-2", "mer-1", "usr-2", "STAFF", MemberStatus.REMOVED));

        boolean activeOrInvited = repository.existsByMerchantIdAndUserIdAndStatusIn(
                "mer-1", "usr-2", Set.of(MemberStatus.ACTIVE, MemberStatus.INVITED)
        );
        boolean firstMemberPresent = repository.existsByMerchantIdAndUserIdAndStatusIn(
                "mer-1", "usr-1", Set.of(MemberStatus.ACTIVE, MemberStatus.INVITED)
        );

        assertThat(activeOrInvited).isFalse();
        assertThat(firstMemberPresent).isTrue();
    }

    @Test
    void findPendingInvitationsByUserId_returnsNonExpiredInvitedRows() {
        merchantRepository.deleteAll();
        MerchantAccountEntity merchant = new MerchantAccountEntity();
        merchant.setUuid("mer-2");
        merchant.setDisplayName("Fresh Mart");
        merchant.setApplicantUserId("usr-owner");
        merchant.setType(MerchantType.THIRD_PARTY);
        merchant.setPrimaryMarketCountryCode("SG");
        merchant.setStatus(MerchantStatus.ACTIVE);
        merchant.setCreatedAt(now);
        merchant.setUpdatedAt(now);
        merchant.setVersion(0L);
        merchantRepository.saveAndFlush(merchant);

        MerchantMemberEntity validInvite = member("mem-inv-1", "mer-2", "usr-invitee", "STAFF", MemberStatus.INVITED);
        validInvite.setInvitedBy("usr-owner");
        validInvite.setInvitationExpiresAt(now.plusSeconds(3600));
        repository.saveAndFlush(validInvite);

        MerchantMemberEntity expiredInvite = member("mem-inv-2", "mer-1", "usr-invitee", "STAFF", MemberStatus.INVITED);
        expiredInvite.setInvitedBy("usr-1");
        expiredInvite.setInvitationExpiresAt(now.minusSeconds(60));
        repository.saveAndFlush(expiredInvite);

        List<MerchantInvitationView> pending = repository.findPendingInvitationsByUserId("usr-invitee", now);
        assertThat(pending).hasSize(1);
        MerchantInvitationView view = pending.getFirst();
        assertThat(view.memberId()).isEqualTo("mem-inv-1");
        assertThat(view.merchantDisplayName()).isEqualTo("Fresh Mart");
    }

    private MerchantMemberEntity member(
            String uuid,
            String merchantId,
            String userId,
            String role,
            MemberStatus status
    ) {
        MerchantMemberEntity entity = new MerchantMemberEntity();
        entity.setUuid(uuid);
        entity.setMerchantId(merchantId);
        entity.setUserId(userId);
        entity.setRole(role);
        entity.setAuthorities(Set.of("AUTH_1"));
        entity.setStatus(status);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        entity.setVersion(0L);
        return entity;
    }
}
