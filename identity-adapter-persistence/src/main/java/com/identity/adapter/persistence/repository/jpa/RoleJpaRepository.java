package com.identity.adapter.persistence.repository.jpa;

import com.identity.adapter.persistence.entity.RoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RoleJpaRepository extends JpaRepository<RoleEntity, Long>, JpaSpecificationExecutor<RoleEntity> {
    Optional<RoleEntity> findByUuid(String uuid);
    Optional<RoleEntity> findByCode(String code);
    Optional<RoleEntity> findByCodeAndScopeKeyIsNull(String code);
    Optional<RoleEntity> findByCodeAndScopeKeyAndScopeId(String code, String scopeKey, String scopeId);
    List<RoleEntity> findAllByScopeKeyIsNullOrScopeKeyAndScopeId(String scopeKey, String scopeId);
    List<RoleEntity> findByCodeIn(Collection<String> codes);
    List<RoleEntity> findByCodeInAndScopeKeyIsNull(Collection<String> codes);
    List<RoleEntity> findByCodeInAndScopeKeyAndScopeId(Collection<String> codes, String scopeKey, String scopeId);
    List<RoleEntity> findTop5ByNameStartingWithIgnoreCase(String name);
}
