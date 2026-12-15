package com.merchant.adapter.persistence.repository.jpa;

import com.merchant.adapter.persistence.entity.MerchantMemberEntity;
import com.merchant.application.model.read.MerchantInvitationView;
import com.merchant.domain.enums.MemberStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MerchantMemberJpaRepository extends JpaRepository<MerchantMemberEntity, Long> {
    Optional<MerchantMemberEntity> findByUuid(String uuid);

    Optional<MerchantMemberEntity> findByMerchantIdAndUserId(String merchantId, String userId);

    List<MerchantMemberEntity> findByMerchantIdOrderByCreatedAtAsc(String merchantId);

    boolean existsByMerchantIdAndUserId(String merchantId, String userId);

    boolean existsByMerchantIdAndUserIdAndStatusIn(
            String merchantId,
            String userId,
            Collection<MemberStatus> statuses
    );

    @Query("""
            select count(m) from MerchantMemberEntity m
            where m.merchantId = :merchantId
              and m.role = :role
              and m.status = :status
            """)
    long countByMerchantIdAndRoleAndStatus(
            @Param("merchantId") String merchantId,
            @Param("role") String role,
            @Param("status") MemberStatus status
    );

    @Query("""
            select new com.merchant.application.model.read.MerchantInvitationView(
                m.uuid,
                m.merchantId,
                a.displayName,
                cast(a.type as string),
                m.userId,
                m.role,
                cast(m.status as string),
                m.invitedBy,
                m.invitationExpiresAt,
                m.createdAt
            )
            from MerchantMemberEntity m, MerchantAccountEntity a
            where m.merchantId = a.uuid
              and m.userId = :userId
              and m.status = com.merchant.domain.enums.MemberStatus.INVITED
              and (m.invitationExpiresAt is null or m.invitationExpiresAt > :now)
            order by m.createdAt desc
            """)
    List<MerchantInvitationView> findPendingInvitationsByUserId(
            @Param("userId") String userId,
            @Param("now") Instant now
    );
}
