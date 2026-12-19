package com.merchant.domain.service;

import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MerchantAuthorityDelegationServiceTest {

    private final MerchantAuthorityDelegationService service = new MerchantAuthorityDelegationService();
    private final Set<String> ceiling = Set.of("CATALOG_READ", "CATALOG_WRITE", "INVENTORY_READ");

    @Test
    void resolveAssignableAuthorities_returnsIntersectionNormalized() {
        Set<String> allowed = service.resolveAssignableAuthorities(
                ceiling,
                Set.of(" catalog_read ", "PLATFORM_ADMIN_WRITE", "inventory_read")
        );

        assertThat(allowed).containsExactlyInAnyOrder("CATALOG_READ", "INVENTORY_READ");
    }

    @Test
    void requireDelegableAuthorities_rejectsAuthorityOutsideIntersection() {
        assertThatThrownBy(() -> service.requireDelegableAuthorities(
                Set.of("CATALOG_WRITE"),
                ceiling,
                Set.of("CATALOG_READ")
        ))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.AuthorityDelegationForbidden.class));
    }
}
