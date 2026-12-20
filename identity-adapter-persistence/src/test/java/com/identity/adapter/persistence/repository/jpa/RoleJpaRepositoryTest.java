package com.identity.adapter.persistence.repository.jpa;

import com.identity.adapter.persistence.entity.AuthorityEntity;
import com.identity.adapter.persistence.entity.RoleEntity;
import com.identity.adapter.persistence.repository.jpa.config.RepositoryTestConfig;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

public class RoleJpaRepositoryTest extends RepositoryTestConfig {

    @Autowired
    private RoleJpaRepository roleJpaRepository;

    @Autowired
    private AuthorityJpaRepository authorityJpaRepository;

    @Autowired
    private EntityManager entityManager;

    private RoleEntity adminRole;
    private RoleEntity userRole;
    private RoleEntity viewerRole;

    @BeforeEach
    void setUp() {
        roleJpaRepository.deleteAll();
        authorityJpaRepository.deleteAll();

        AuthorityEntity readAuth = new AuthorityEntity();
        readAuth.setUuid("authority-read");
        readAuth.setCode("READ");
        readAuth.setCategory("identity");
        readAuth.setOwnerKey("identity");
        readAuth.setSourceRevision(1);
        readAuth.setName("Read");
        readAuth.setActive(true);

        AuthorityEntity writeAuth = new AuthorityEntity();
        writeAuth.setUuid("authority-write");
        writeAuth.setCode("WRITE");
        writeAuth.setCategory("identity");
        writeAuth.setOwnerKey("identity");
        writeAuth.setSourceRevision(1);
        writeAuth.setName("Write");
        writeAuth.setActive(true);

        authorityJpaRepository.saveAll(List.of(readAuth, writeAuth));

        adminRole = new RoleEntity();
        adminRole.setUuid("uuid-admin");
        adminRole.setCode("ADMIN");
        adminRole.setName("Administrator");
        adminRole.setDescription("Full access role");
        adminRole.setActive(true);
        adminRole.setAuthorities(Set.of(readAuth, writeAuth));

        userRole = new RoleEntity();
        userRole.setUuid("uuid-user");
        userRole.setCode("USER");
        userRole.setName("Standard User");
        userRole.setActive(true);
        userRole.setAuthorities(Set.of(readAuth));

        viewerRole = new RoleEntity();
        viewerRole.setUuid("uuid-viewer");
        viewerRole.setCode("VIEWER");
        viewerRole.setName("Viewer");
        viewerRole.setActive(false);

        roleJpaRepository.saveAll(List.of(adminRole, userRole, viewerRole));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void findByCode_returnsEntity_whenExists() {
        Optional<RoleEntity> result = roleJpaRepository.findByCode("ADMIN");

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("Administrator");
        assertThat(result.get().getUuid()).isEqualTo("uuid-admin");
        assertThat(result.get().getDescription()).isEqualTo("Full access role");
        assertThat(result.get().isActive()).isTrue();
    }

    @Test
    void findByCode_returnsEmpty_whenNotExists() {
        Optional<RoleEntity> result = roleJpaRepository.findByCode("NON_EXISTENT");

        assertThat(result).isEmpty();
    }

    @Test
    void findByCode_loadsAuthorities() {
        Optional<RoleEntity> result = roleJpaRepository.findByCode("ADMIN");

        assertThat(result).isPresent();
        assertThat(result.get().getAuthorities()).hasSize(2);
        assertThat(result.get().getAuthorities())
                .extracting(AuthorityEntity::getCode)
                .containsExactlyInAnyOrder("READ", "WRITE");
    }

    @Test
    void roleAuthorities_canBeSharedAcrossRoles() {
        RoleEntity admin = roleJpaRepository.findByCode("ADMIN").orElseThrow();
        RoleEntity user = roleJpaRepository.findByCode("USER").orElseThrow();

        AuthorityEntity adminRead = admin.getAuthorities().stream()
                .filter(authority -> authority.getCode().equals("READ"))
                .findFirst()
                .orElseThrow();
        AuthorityEntity userRead = user.getAuthorities().stream()
                .filter(authority -> authority.getCode().equals("READ"))
                .findFirst()
                .orElseThrow();

        assertThat(adminRead.getUuid()).isEqualTo(userRead.getUuid());
        assertThat(adminRead.getUuid()).isEqualTo("authority-read");
    }

    @Test
    void findByCodeIn_returnsMatchingRoles() {
        List<RoleEntity> result = roleJpaRepository.findByCodeIn(List.of("ADMIN", "USER"));

        assertThat(result).hasSize(2);
        assertThat(result).extracting(RoleEntity::getCode)
                .containsExactlyInAnyOrder("ADMIN", "USER");
    }

    @Test
    void findByCodeIn_returnsPartialMatch() {
        List<RoleEntity> result = roleJpaRepository.findByCodeIn(List.of("ADMIN", "UNKNOWN"));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getCode()).isEqualTo("ADMIN");
    }

    @Test
    void findByCodeIn_returnsEmpty_whenNoneMatch() {
        List<RoleEntity> result = roleJpaRepository.findByCodeIn(List.of("X", "Y"));

        assertThat(result).isEmpty();
    }

    @Test
    void findByCodeIn_returnsAllRequested() {
        List<RoleEntity> result = roleJpaRepository.findByCodeIn(List.of("ADMIN", "USER", "VIEWER"));

        assertThat(result).hasSize(3);
    }

    @Test
    void findAll_returnsAllRoles() {
        List<RoleEntity> result = roleJpaRepository.findAll();

        assertThat(result).hasSize(3);
        assertThat(result).extracting(RoleEntity::getCode)
                .containsExactlyInAnyOrder("ADMIN", "USER", "VIEWER");
    }

    @Test
    void findTop5ByNameStartingWithIgnoreCase_returnsMatchingRoles() {
        List<RoleEntity> result = roleJpaRepository.findTop5ByNameStartingWithIgnoreCase("admin");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getName()).isEqualTo("Administrator");
        assertThat(result.getFirst().getCode()).isEqualTo("ADMIN");
        assertThat(result.getFirst().getUuid()).isEqualTo("uuid-admin");
    }

    @Test
    void findTop5ByNameStartingWithIgnoreCase_returnsEmpty_whenNoMatch() {
        List<RoleEntity> result = roleJpaRepository.findTop5ByNameStartingWithIgnoreCase("xyz");

        assertThat(result).isEmpty();
    }

    @Test
    void findTop5ByNameStartingWithIgnoreCase_matchesMultiple() {
        List<RoleEntity> result = roleJpaRepository.findTop5ByNameStartingWithIgnoreCase("v");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getName()).isEqualTo("Viewer");
        
        List<RoleEntity> result2 = roleJpaRepository.findTop5ByNameStartingWithIgnoreCase("s");

        assertThat(result2).hasSize(1);
        assertThat(result2.getFirst().getName()).isEqualTo("Standard User");
    }
}
