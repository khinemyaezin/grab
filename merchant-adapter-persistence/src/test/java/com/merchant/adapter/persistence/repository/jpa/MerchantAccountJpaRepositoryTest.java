package com.merchant.adapter.persistence.repository.jpa;

import com.merchant.domain.enums.MerchantStatus;
import com.merchant.domain.enums.MerchantType;
import com.merchant.adapter.persistence.entity.MerchantAccountEntity;
import com.merchant.adapter.persistence.repository.jpa.config.RepositoryTestConfig;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class MerchantAccountJpaRepositoryTest extends RepositoryTestConfig {

    @Autowired
    private MerchantAccountJpaRepository repository;

    @Autowired
    private EntityManager entityManager;

    private final Instant now = Instant.parse("2026-10-11T10:00:00Z");

    @BeforeEach
    void setUp() {
        repository.deleteAll();

        repository.save(createEntity("m1", "user1", MerchantType.FIRST_PARTY_RETAILER, MerchantStatus.ACTIVE, "US", "REG123", now.minusSeconds(60)));
        repository.save(createEntity("m2", "user1", MerchantType.FIRST_PARTY_RETAILER, MerchantStatus.DRAFT, "US", "REG124", now));
        repository.save(createEntity("m3", "user2", MerchantType.THIRD_PARTY, MerchantStatus.PENDING_REVIEW, "UK", "REG999", now));
        entityManager.flush();
        entityManager.clear();
    }

    private MerchantAccountEntity createEntity(String uuid, String applicantId, MerchantType type, MerchantStatus status, String countryCode, String regNum, Instant createdAt) {
        MerchantAccountEntity entity = new MerchantAccountEntity();
        entity.setUuid(uuid);
        entity.setDisplayName("Merchant " + uuid);
        entity.setApplicantUserId(applicantId);
        entity.setType(type);
        entity.setPrimaryMarketCountryCode(countryCode != null ? countryCode : "US");
        entity.setStatus(status);
        entity.setRegistrationCountryCode(countryCode);
        entity.setRegistrationNumber(regNum);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(createdAt);
        entity.setVersion(0L);
        return entity;
    }

    @Test
    void findByUuid_withValidUuid_shouldReturnEntity() {
        Optional<MerchantAccountEntity> result = repository.findByUuid("m1");
        Assertions.assertTrue(result.isPresent());
        Assertions.assertEquals("user1", result.get().getApplicantUserId());
    }

    @Test
    void findByApplicantUserIdOrderByCreatedAtDesc_withValidApplicantId_shouldReturnEntitiesInOrder() {
        List<MerchantAccountEntity> results = repository.findByApplicantUserIdOrderByCreatedAtDesc("user1");
        Assertions.assertEquals(2, results.size());
        Assertions.assertEquals("m2", results.get(0).getUuid());
        Assertions.assertEquals("m1", results.get(1).getUuid());
    }

    @Test
    void findByStatusOrderByCreatedAt_withValidStatus_shouldReturnEntitiesInOrder() {
        List<MerchantAccountEntity> results = repository.findByStatusOrderByCreatedAt(MerchantStatus.ACTIVE);
        Assertions.assertEquals(1, results.size());
        Assertions.assertEquals("m1", results.get(0).getUuid());
    }

    @Test
    void findByApplicantUserIdAndTypeOrderByCreatedAtDesc_withMultipleRecords_shouldReturnLatestFirst() {
        repository.save(createEntity("m4", "user2", MerchantType.THIRD_PARTY, MerchantStatus.REJECTED, "UK", "REG998", now.minusSeconds(120)));
        entityManager.flush();
        entityManager.clear();
        List<MerchantAccountEntity> results =
                repository.findByApplicantUserIdAndTypeOrderByCreatedAtDesc("user2", MerchantType.THIRD_PARTY);
        Assertions.assertEquals(2, results.size());
        Assertions.assertEquals("m3", results.get(0).getUuid());
        Assertions.assertEquals("m4", results.get(1).getUuid());
    }

    @Test
    void existsOpenApplication_withOpenApplication_shouldReturnTrueAndFalseAppropriately() {
        boolean exists = repository.existsOpenApplication("user1", MerchantType.FIRST_PARTY_RETAILER);
        Assertions.assertTrue(exists);

        boolean exists2 = repository.existsOpenApplication("user3", MerchantType.FIRST_PARTY_RETAILER);
        Assertions.assertFalse(exists2);
    }

    @Test
    void existsRegistration_withExistingRegistration_shouldReturnTrueAndIgnoreTerminalStatuses() {
        boolean exists = repository.existsRegistration("US", "REG123", "m2");
        Assertions.assertTrue(exists);

        boolean existsSelf = repository.existsRegistration("US", "REG123", "m1");
        Assertions.assertFalse(existsSelf);

        repository.save(createEntity("m5", "user3", MerchantType.THIRD_PARTY, MerchantStatus.REJECTED, "SG", "UEN555", now));
        entityManager.flush();
        entityManager.clear();
        boolean existsRejected = repository.existsRegistration("SG", "UEN555", "m6");
        Assertions.assertFalse(existsRejected);
    }
}
