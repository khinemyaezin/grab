package com.identity.adapter.persistence.entity.meta;

import com.identity.adapter.persistence.entity.SecurityManifestRevisionEntity;
import jakarta.persistence.metamodel.SingularAttribute;
import jakarta.persistence.metamodel.StaticMetamodel;

import java.time.Instant;

@StaticMetamodel(SecurityManifestRevisionEntity.class)
public class SecurityManifestRevisionEntity_ {
    public static volatile SingularAttribute<SecurityManifestRevisionEntity, Long> id;
    public static volatile SingularAttribute<SecurityManifestRevisionEntity, String> eventId;
    public static volatile SingularAttribute<SecurityManifestRevisionEntity, String> moduleKey;
    public static volatile SingularAttribute<SecurityManifestRevisionEntity, Integer> revision;
    public static volatile SingularAttribute<SecurityManifestRevisionEntity, String> contentDigest;
    public static volatile SingularAttribute<SecurityManifestRevisionEntity, String> payload;
    public static volatile SingularAttribute<SecurityManifestRevisionEntity, String> status;
    public static volatile SingularAttribute<SecurityManifestRevisionEntity, String> dependencyError;
    public static volatile SingularAttribute<SecurityManifestRevisionEntity, Instant> receivedAt;
    public static volatile SingularAttribute<SecurityManifestRevisionEntity, Instant> appliedAt;
    public static volatile SingularAttribute<SecurityManifestRevisionEntity, Long> rowVersion;

    public static final String ID = "id";
    public static final String EVENT_ID = "eventId";
    public static final String MODULE_KEY = "moduleKey";
    public static final String REVISION = "revision";
    public static final String CONTENT_DIGEST = "contentDigest";
    public static final String PAYLOAD = "payload";
    public static final String STATUS = "status";
    public static final String DEPENDENCY_ERROR = "dependencyError";
    public static final String RECEIVED_AT = "receivedAt";
    public static final String APPLIED_AT = "appliedAt";
    public static final String ROW_VERSION = "rowVersion";
}
