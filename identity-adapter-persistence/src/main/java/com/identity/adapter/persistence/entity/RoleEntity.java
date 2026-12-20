package com.identity.adapter.persistence.entity;

import com.identity.domain.enums.RoleKind;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(
        name = "roles",
        indexes = {
                @Index(name = "idx_roles_scope", columnList = "scope_key, scope_id")
        }
)
public class RoleEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String uuid;

    @Column(nullable = false, updatable = false)
    private String code;

    @Column(name = "scope_key")
    private String scopeKey;

    @Column(name = "scope_id")
    private String scopeId;

    @Column(nullable = false)
    private String name;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_kind", nullable = false)
    private RoleKind kind = RoleKind.CUSTOM;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private boolean assignable = true;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "role_authorities", joinColumns = @JoinColumn(name = "role_id"), inverseJoinColumns = @JoinColumn(name = "authority_id"))
    private Set<AuthorityEntity> authorities = new LinkedHashSet<>();
}
