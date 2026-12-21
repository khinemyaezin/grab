package com.identity.adapter.persistence.entity.meta;

import com.identity.adapter.persistence.entity.AuthorityEntity;
import com.identity.adapter.persistence.entity.RoleEntity;
import com.identity.domain.enums.RoleKind;
import jakarta.persistence.metamodel.SetAttribute;
import jakarta.persistence.metamodel.SingularAttribute;
import jakarta.persistence.metamodel.StaticMetamodel;

@StaticMetamodel(RoleEntity.class)
public class RoleEntity_ {
    public static volatile SingularAttribute<RoleEntity, Long> id;
    public static volatile SingularAttribute<RoleEntity, String> uuid;
    public static volatile SingularAttribute<RoleEntity, String> code;
    public static volatile SingularAttribute<RoleEntity, String> scopeKey;
    public static volatile SingularAttribute<RoleEntity, String> scopeId;
    public static volatile SingularAttribute<RoleEntity, String> name;
    public static volatile SingularAttribute<RoleEntity, String> description;
    public static volatile SingularAttribute<RoleEntity, RoleKind> kind;
    public static volatile SingularAttribute<RoleEntity, Boolean> active;
    public static volatile SingularAttribute<RoleEntity, Boolean> assignable;
    public static volatile SetAttribute<RoleEntity, AuthorityEntity> authorities;

    public static final String ID = "id";
    public static final String UUID = "uuid";
    public static final String CODE = "code";
    public static final String SCOPE_KEY = "scopeKey";
    public static final String SCOPE_ID = "scopeId";
    public static final String NAME = "name";
    public static final String DESCRIPTION = "description";
    public static final String KIND = "kind";
    public static final String ACTIVE = "active";
    public static final String ASSIGNABLE = "assignable";
    public static final String AUTHORITIES = "authorities";
}
