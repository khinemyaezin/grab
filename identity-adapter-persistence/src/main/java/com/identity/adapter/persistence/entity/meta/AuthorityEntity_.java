package com.identity.adapter.persistence.entity.meta;

import com.identity.adapter.persistence.entity.AuthorityEntity;
import jakarta.persistence.metamodel.SingularAttribute;
import jakarta.persistence.metamodel.StaticMetamodel;

@StaticMetamodel(AuthorityEntity.class)
public class AuthorityEntity_ {
    public static volatile SingularAttribute<AuthorityEntity, Long> id;
    public static volatile SingularAttribute<AuthorityEntity, String> uuid;
    public static volatile SingularAttribute<AuthorityEntity, String> code;
    public static volatile SingularAttribute<AuthorityEntity, String> category;
    public static volatile SingularAttribute<AuthorityEntity, String> name;
    public static volatile SingularAttribute<AuthorityEntity, String> description;
    public static volatile SingularAttribute<AuthorityEntity, Boolean> active;
    public static volatile SingularAttribute<AuthorityEntity, String> ownerKey;
    public static volatile SingularAttribute<AuthorityEntity, String> providerLifecycle;
    public static volatile SingularAttribute<AuthorityEntity, Integer> sourceRevision;

    public static final String ID = "id";
    public static final String UUID = "uuid";
    public static final String CODE = "code";
    public static final String CATEGORY = "category";
    public static final String NAME = "name";
    public static final String DESCRIPTION = "description";
    public static final String ACTIVE = "active";
    public static final String OWNER_KEY = "ownerKey";
    public static final String PROVIDER_LIFECYCLE = "providerLifecycle";
    public static final String SOURCE_REVISION = "sourceRevision";
}
