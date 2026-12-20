package com.identity.adapter.persistence.adapter;

import com.grab.framework.support.PersistenceExecutor;
import com.identity.adapter.persistence.entity.UserEntity;
import com.identity.application.model.read.IdentityUserSummary;
import com.identity.application.port.outbound.UserQueryPort;
import com.identity.application.model.read.UserAssignmentView;
import com.identity.application.model.read.UserListView;
import com.identity.adapter.persistence.repository.jpa.UserJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class UserQueryAdapter implements UserQueryPort {

    private final UserJpaRepository userJpaRepository;
    private final PersistenceExecutor executor;

    @Override
    public List<UserAssignmentView> queryUserAndByUserId(String userId) {
        return executor.query("User", () -> userJpaRepository.queryUserAndByUserId(userId));
    }

    @Override
    public Page<UserListView> findAll(Pageable pageable) {
        return executor.query("User", () -> userJpaRepository.findAll(pageable)
                .map(user -> new UserListView(
                        user.getUuid(),
                        user.getEmail(),
                        user.getStatus().name(),
                        user.getCreatedAt().toString()
                )));
    }

    @Override
    public Optional<IdentityUserSummary> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return executor.query("User", () -> userJpaRepository.findByEmailIgnoreCase(email.trim())
                .map(user -> new IdentityUserSummary(user.getUuid(), user.getEmail())));
    }

    @Override
    public Map<String, IdentityUserSummary> findByUserIds(Set<String> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        return executor.query("User", () -> {
            List<UserEntity> found = userJpaRepository.findByUuidIn(userIds);
            Map<String, IdentityUserSummary> summaries = new HashMap<>();
            for (UserEntity user : found) {
                String uuid = user.getUuid();
                summaries.put(uuid, new IdentityUserSummary(uuid, user.getEmail()));
            }
            return Map.copyOf(summaries);
        });
    }
}
