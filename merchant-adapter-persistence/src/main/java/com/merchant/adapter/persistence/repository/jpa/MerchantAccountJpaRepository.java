package com.merchant.adapter.persistence.repository.jpa;

import com.merchant.domain.enums.MerchantStatus;
import com.merchant.domain.enums.MerchantType;
import com.merchant.adapter.persistence.entity.MerchantAccountEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MerchantAccountJpaRepository extends JpaRepository<MerchantAccountEntity, Long> {
    Optional<MerchantAccountEntity> findByUuid(String uuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select merchant from MerchantAccountEntity merchant where merchant.uuid = :uuid")
    Optional<MerchantAccountEntity> findByUuidForUpdate(@Param("uuid") String uuid);
    List<MerchantAccountEntity> findByUuidIn(Collection<String> uuids);
    List<MerchantAccountEntity> findByApplicantUserIdOrderByCreatedAtDesc(String applicantUserId);
    List<MerchantAccountEntity> findByApplicantUserIdAndTypeOrderByCreatedAtDesc(String applicantUserId, MerchantType type);
    List<MerchantAccountEntity> findByStatusOrderByCreatedAt(MerchantStatus status);

    @Query("""
            select (count(merchant) > 0) from MerchantAccountEntity merchant
            where merchant.applicantUserId = :applicantUserId
              and merchant.type = :type
              and merchant.status in (
                com.merchant.domain.enums.MerchantStatus.DRAFT,
                com.merchant.domain.enums.MerchantStatus.PENDING_REVIEW,
                com.merchant.domain.enums.MerchantStatus.CHANGES_REQUESTED,
                com.merchant.domain.enums.MerchantStatus.ACTIVE,
                com.merchant.domain.enums.MerchantStatus.SUSPENDED
              )
            """)
    boolean existsOpenApplication(@Param("applicantUserId") String applicantUserId,
                                  @Param("type") MerchantType type);

    @Query("""
            select (count(merchant) > 0) from MerchantAccountEntity merchant
            where merchant.registrationCountryCode = :countryCode
              and merchant.registrationNumber = :registrationNumber
              and merchant.uuid <> :excludingUuid
              and merchant.status not in (
                com.merchant.domain.enums.MerchantStatus.REJECTED,
                com.merchant.domain.enums.MerchantStatus.CLOSED
              )
            """)
    boolean existsRegistration(@Param("countryCode") String countryCode,
                               @Param("registrationNumber") String registrationNumber,
                               @Param("excludingUuid") String excludingUuid);
}
