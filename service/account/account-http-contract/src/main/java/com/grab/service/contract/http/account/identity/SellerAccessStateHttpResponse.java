package com.grab.service.contract.http.account.identity;

import java.util.Set;

public record SellerAccessStateHttpResponse(
        String status,
        String userId,
        String email,
        long authenticationVersion,
        String assignmentId,
        String scopeKey,
        String scopeId,
        Set<String> roles,
        Set<String> authorities,
        long merchantRevision,
        long storefrontRevision
) {}
