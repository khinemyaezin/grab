package com.identity.application.port.outbound;

import com.identity.application.model.read.IdentityUserSummary;
import com.identity.application.model.read.UserAssignmentView;
import com.identity.application.model.read.UserListView;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface UserQueryPort {
    List<UserAssignmentView> queryUserAndByUserId(String userId);

    Page<UserListView> findAll(Pageable pageable);

    Optional<IdentityUserSummary> findByEmail(String email);

    Map<String, IdentityUserSummary> findByUserIds(Set<String> userIds);
}
