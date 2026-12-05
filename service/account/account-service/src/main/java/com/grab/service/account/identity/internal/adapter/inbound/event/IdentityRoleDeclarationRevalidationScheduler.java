package com.grab.service.account.identity.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.scheduling.SingletonJob;
import com.grab.framework.scheduling.SingletonJobExecutor;
import com.grab.framework.security.role.RoleDeclaration;
import com.grab.scheduling.infrastructure.ClusterSingletonJob;
import com.identity.application.model.read.ListWaitingRoleDeclarationsQuery;
import com.identity.application.model.read.WaitingRoleDeclarationView;
import com.identity.application.model.write.RegisterRoleDeclarationCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
public class IdentityRoleDeclarationRevalidationScheduler {

    private static final String REVALIDATION_JOB_NAME = "identity.role-declaration.revalidation";
    private static final SingletonJob REVALIDATION_JOB = new SingletonJob(
            REVALIDATION_JOB_NAME, Duration.ofMinutes(5), Duration.ofSeconds(20));

    private static final Logger log = Loggers.getLogger(IdentityRoleDeclarationRevalidationScheduler.class);
    private final QueryBus queries;
    private final CommandBus commands;
    private final int batchSize;
    private final SingletonJobExecutor singletonJobExecutor;

    public IdentityRoleDeclarationRevalidationScheduler(
            @Qualifier("accountQueryBus") QueryBus queries,
            @Qualifier("accountCommandBus") CommandBus commands,
            @Value("${security.role-declaration.revalidation.batch-size:100}") int batchSize,
            @Qualifier("identitySingletonJobExecutor") SingletonJobExecutor singletonJobExecutor) {
        this.queries = queries;
        this.commands = commands;
        this.batchSize = batchSize;
        this.singletonJobExecutor = singletonJobExecutor;
    }

    @ClusterSingletonJob(REVALIDATION_JOB_NAME)
    @Scheduled(fixedDelayString = "${security.role-declaration.revalidation.fixed-delay-ms:30000}")
    public void revalidate() {
        singletonJobExecutor.execute(REVALIDATION_JOB, this::revalidateBatch);
    }

    private void revalidateBatch() {
        ListWaitingRoleDeclarationsQuery query = new ListWaitingRoleDeclarationsQuery(batchSize);
        List<WaitingRoleDeclarationView> candidates = queries.dispatch(query);
        for (WaitingRoleDeclarationView candidate : candidates) {
            revalidateCandidate(candidate);
        }
    }

    private void revalidateCandidate(WaitingRoleDeclarationView candidate) {
        RoleDeclaration declaration = candidate.declaration();
        String contentDigest = candidate.contentDigest();
        Instant receivedAt = candidate.receivedAt();
        RegisterRoleDeclarationCommand command = new RegisterRoleDeclarationCommand(
                declaration, contentDigest, receivedAt, true);
        try {
            commands.dispatch(command);
        } catch (RuntimeException exception) {
            String owner = declaration.owner();
            String roleCode = declaration.roleCode();
            int revision = declaration.declarationRevision();
            log.warn("Role declaration revalidation failed owner: {}, roleCode: {}, revision: {}",
                    owner, roleCode, revision, exception);
        }
    }
}
