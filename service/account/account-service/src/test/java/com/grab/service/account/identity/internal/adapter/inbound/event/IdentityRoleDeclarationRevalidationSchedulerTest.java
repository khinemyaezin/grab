package com.grab.service.account.identity.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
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
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdentityRoleDeclarationRevalidationSchedulerTest {

    @Mock
    private QueryBus queryBus;

    @Mock
    private CommandBus commandBus;

    @Mock
    private SingletonJobExecutor jobExecutor;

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
        ListWaitingRoleDeclarationsQuery expectedQuery = new ListWaitingRoleDeclarationsQuery(50);

        when(jobExecutor.execute(any(SingletonJob.class), any(Runnable.class))).thenAnswer(invocation -> {
            Runnable task = invocation.getArgument(1);
            task.run();
            return true;
        });
        when(queryBus.dispatch(expectedQuery)).thenReturn(waitingViews);

        IdentityRoleDeclarationRevalidationScheduler scheduler = new IdentityRoleDeclarationRevalidationScheduler(
                queryBus, commandBus, 50, jobExecutor);

        scheduler.revalidate();

        ArgumentCaptor<SingletonJob> jobCaptor = ArgumentCaptor.forClass(SingletonJob.class);
        verify(jobExecutor).execute(jobCaptor.capture(), any(Runnable.class));
        SingletonJob capturedJob = jobCaptor.getValue();
        String jobName = capturedJob.name();
        assertThat(jobName).isEqualTo("identity.role-declaration.revalidation");

        verify(queryBus).dispatch(expectedQuery);

        RegisterRoleDeclarationCommand expectedFirstCommand = new RegisterRoleDeclarationCommand(
                merchantAdmin, firstDigest, firstReceivedAt, true);
        RegisterRoleDeclarationCommand expectedSecondCommand = new RegisterRoleDeclarationCommand(
                secondRole, secondDigest, secondReceivedAt, true);
        verify(commandBus).dispatch(expectedFirstCommand);
        verify(commandBus).dispatch(expectedSecondCommand);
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
        ListWaitingRoleDeclarationsQuery expectedQuery = new ListWaitingRoleDeclarationsQuery(100);
        RegisterRoleDeclarationCommand failingCommand = new RegisterRoleDeclarationCommand(
                failingDeclaration, failingDigest, firstReceivedAt, true);
        RegisterRoleDeclarationCommand succeedingCommand = new RegisterRoleDeclarationCommand(
                succeedingDeclaration, succeedingDigest, secondReceivedAt, true);
        RegisterRoleDeclarationResult appliedResult = new RegisterRoleDeclarationResult(
                "MERCHANT_VIEWER", "merchant", 1, "APPLIED", null);

        when(jobExecutor.execute(any(SingletonJob.class), any(Runnable.class))).thenAnswer(invocation -> {
            Runnable task = invocation.getArgument(1);
            task.run();
            return true;
        });
        when(queryBus.dispatch(expectedQuery)).thenReturn(waitingViews);
        when(commandBus.dispatch(failingCommand)).thenThrow(new IllegalStateException("Simulated failure"));
        when(commandBus.dispatch(succeedingCommand)).thenReturn(appliedResult);

        IdentityRoleDeclarationRevalidationScheduler scheduler = new IdentityRoleDeclarationRevalidationScheduler(
                queryBus, commandBus, 100, jobExecutor);

        scheduler.revalidate();

        verify(commandBus).dispatch(failingCommand);
        verify(commandBus).dispatch(succeedingCommand);
    }

    @Test
    void revalidateDoesNotQueryWhenSingletonLockNotAcquired() {
        when(jobExecutor.execute(any(SingletonJob.class), any(Runnable.class))).thenReturn(false);

        IdentityRoleDeclarationRevalidationScheduler scheduler = new IdentityRoleDeclarationRevalidationScheduler(
                queryBus, commandBus, 100, jobExecutor);

        scheduler.revalidate();

        ArgumentCaptor<SingletonJob> jobCaptor = ArgumentCaptor.forClass(SingletonJob.class);
        verify(jobExecutor).execute(jobCaptor.capture(), any(Runnable.class));
        SingletonJob capturedJob = jobCaptor.getValue();
        String jobName = capturedJob.name();
        assertThat(jobName).isEqualTo("identity.role-declaration.revalidation");

        verifyNoInteractions(queryBus);
        verifyNoInteractions(commandBus);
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
}
