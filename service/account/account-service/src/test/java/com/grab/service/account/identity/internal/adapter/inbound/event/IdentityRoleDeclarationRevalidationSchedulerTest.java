package com.grab.service.account.identity.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.Query;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.scheduling.SingletonJob;
import com.grab.framework.scheduling.SingletonJobExecutor;
import com.grab.framework.security.role.RoleDeclaration;
import com.grab.framework.security.role.RolePermissionReference;
import com.identity.application.model.read.ListWaitingRoleDeclarationsQuery;
import com.identity.application.model.read.WaitingRoleDeclarationView;
import com.identity.application.model.write.RegisterRoleDeclarationCommand;
import com.identity.application.model.write.RegisterRoleDeclarationResult;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class IdentityRoleDeclarationRevalidationSchedulerTest {

    @Test
    void revalidateQueriesWaitingDeclarationsAndDispatchesCommandsWithRevalidationEnabled() {
        RoleDeclaration merchantAdmin = declaration("MERCHANT_ADMIN");
        String firstDigest = merchantAdmin.contentDigest();
        Instant firstReceivedAt = Instant.parse("2026-12-03T10:00:00Z");
        WaitingRoleDeclarationView firstView = new WaitingRoleDeclarationView(
                merchantAdmin, "evt-1", firstDigest, firstReceivedAt);

        RoleDeclaration secondRole = declaration("MERCHANT_VIEWER");
        String secondDigest = secondRole.contentDigest();
        Instant secondReceivedAt = Instant.parse("2026-12-03T10:01:00Z");
        WaitingRoleDeclarationView secondView = new WaitingRoleDeclarationView(
                secondRole, "evt-2", secondDigest, secondReceivedAt);

        List<WaitingRoleDeclarationView> waitingViews = List.of(firstView, secondView);
        RecordingQueryBus queryBus = new RecordingQueryBus(waitingViews);
        RecordingCommandBus commandBus = new RecordingCommandBus(null);
        RecordingSingletonJobExecutor jobExecutor = new RecordingSingletonJobExecutor(true);

        IdentityRoleDeclarationRevalidationScheduler scheduler = new IdentityRoleDeclarationRevalidationScheduler(
                queryBus, commandBus, 50, jobExecutor);

        scheduler.revalidate();

        List<String> executedJobs = jobExecutor.executedJobs();
        assertThat(executedJobs).containsExactly("identity.role-declaration.revalidation");

        List<Query<?>> dispatchedQueries = queryBus.dispatchedQueries();
        ListWaitingRoleDeclarationsQuery expectedQuery = new ListWaitingRoleDeclarationsQuery(50);
        assertThat(dispatchedQueries).containsExactly(expectedQuery);

        List<RegisterRoleDeclarationCommand> dispatchedCommands = commandBus.dispatchedCommands();
        RegisterRoleDeclarationCommand expectedFirstCommand = new RegisterRoleDeclarationCommand(
                merchantAdmin, firstDigest, firstReceivedAt, true);
        RegisterRoleDeclarationCommand expectedSecondCommand = new RegisterRoleDeclarationCommand(
                secondRole, secondDigest, secondReceivedAt, true);
        assertThat(dispatchedCommands).containsExactly(expectedFirstCommand, expectedSecondCommand);
    }

    @Test
    void revalidateContinuesBatchWhenSingleCandidateFails() {
        RoleDeclaration failingDeclaration = declaration("MERCHANT_ADMIN");
        String failingDigest = failingDeclaration.contentDigest();
        Instant firstReceivedAt = Instant.parse("2026-12-03T10:00:00Z");
        WaitingRoleDeclarationView firstView = new WaitingRoleDeclarationView(
                failingDeclaration, "evt-1", failingDigest, firstReceivedAt);

        RoleDeclaration succeedingDeclaration = declaration("MERCHANT_VIEWER");
        String succeedingDigest = succeedingDeclaration.contentDigest();
        Instant secondReceivedAt = Instant.parse("2026-12-03T10:01:00Z");
        WaitingRoleDeclarationView secondView = new WaitingRoleDeclarationView(
                succeedingDeclaration, "evt-2", succeedingDigest, secondReceivedAt);

        List<WaitingRoleDeclarationView> waitingViews = List.of(firstView, secondView);
        RecordingQueryBus queryBus = new RecordingQueryBus(waitingViews);
        RecordingCommandBus commandBus = new RecordingCommandBus("MERCHANT_ADMIN");
        RecordingSingletonJobExecutor jobExecutor = new RecordingSingletonJobExecutor(true);

        IdentityRoleDeclarationRevalidationScheduler scheduler = new IdentityRoleDeclarationRevalidationScheduler(
                queryBus, commandBus, 100, jobExecutor);

        scheduler.revalidate();

        List<RegisterRoleDeclarationCommand> dispatchedCommands = commandBus.dispatchedCommands();
        assertThat(dispatchedCommands).hasSize(2);
        RegisterRoleDeclarationCommand secondDispatchedCommand = dispatchedCommands.get(1);
        RoleDeclaration secondDeclaration = secondDispatchedCommand.declaration();
        String secondRoleCode = secondDeclaration.roleCode();
        assertThat(secondRoleCode).isEqualTo("MERCHANT_VIEWER");
    }

    @Test
    void revalidateDoesNotQueryWhenSingletonLockNotAcquired() {
        List<WaitingRoleDeclarationView> emptyViews = List.of();
        RecordingQueryBus queryBus = new RecordingQueryBus(emptyViews);
        RecordingCommandBus commandBus = new RecordingCommandBus(null);
        RecordingSingletonJobExecutor jobExecutor = new RecordingSingletonJobExecutor(false);

        IdentityRoleDeclarationRevalidationScheduler scheduler = new IdentityRoleDeclarationRevalidationScheduler(
                queryBus, commandBus, 100, jobExecutor);

        scheduler.revalidate();

        List<String> executedJobs = jobExecutor.executedJobs();
        assertThat(executedJobs).containsExactly("identity.role-declaration.revalidation");

        List<Query<?>> dispatchedQueries = queryBus.dispatchedQueries();
        assertThat(dispatchedQueries).isEmpty();

        List<RegisterRoleDeclarationCommand> dispatchedCommands = commandBus.dispatchedCommands();
        assertThat(dispatchedCommands).isEmpty();
    }

    private static RoleDeclaration declaration(String roleCode) {
        Map<String, Integer> minimumOwnerRevisions = Map.of("merchant", 1);
        RolePermissionReference profileRead = new RolePermissionReference("merchant", "MERCHANT_PROFILE_READ");
        List<RolePermissionReference> permissions = List.of(profileRead);
        return new RoleDeclaration(
                "merchant",
                roleCode,
                "merchant.account",
                1,
                minimumOwnerRevisions,
                permissions
        );
    }

    private static final class RecordingQueryBus implements QueryBus {
        private final List<WaitingRoleDeclarationView> response;
        private final List<Query<?>> dispatched = new ArrayList<>();

        private RecordingQueryBus(List<WaitingRoleDeclarationView> response) {
            this.response = response;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <R> R dispatch(Query<R> query) {
            dispatched.add(query);
            return (R) response;
        }

        private List<Query<?>> dispatchedQueries() {
            return dispatched;
        }
    }

    private static final class RecordingCommandBus implements CommandBus {
        private final String failingRoleCode;
        private final List<RegisterRoleDeclarationCommand> dispatched = new ArrayList<>();

        private RecordingCommandBus(String failingRoleCode) {
            this.failingRoleCode = failingRoleCode;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <R> R dispatch(Command<R> command) {
            RegisterRoleDeclarationCommand registerCommand = (RegisterRoleDeclarationCommand) command;
            dispatched.add(registerCommand);
            RoleDeclaration declaration = registerCommand.declaration();
            String roleCode = declaration.roleCode();
            if (roleCode.equals(failingRoleCode)) {
                throw new IllegalStateException("Simulated failure for " + roleCode);
            }
            String owner = declaration.owner();
            int revision = declaration.declarationRevision();
            RegisterRoleDeclarationResult result = new RegisterRoleDeclarationResult(
                    roleCode,
                    owner,
                    revision,
                    "APPLIED",
                    null
            );
            return (R) result;
        }

        private List<RegisterRoleDeclarationCommand> dispatchedCommands() {
            return dispatched;
        }
    }

    private static final class RecordingSingletonJobExecutor implements SingletonJobExecutor {
        private final AtomicBoolean acquireLock;
        private final List<String> jobs = new ArrayList<>();

        private RecordingSingletonJobExecutor(boolean acquireLock) {
            this.acquireLock = new AtomicBoolean(acquireLock);
        }

        @Override
        public boolean execute(SingletonJob job, Runnable task) {
            String jobName = job.name();
            jobs.add(jobName);
            boolean acquired = acquireLock.get();
            if (!acquired) {
                return false;
            }
            task.run();
            return true;
        }

        private List<String> executedJobs() {
            return jobs;
        }
    }
}
