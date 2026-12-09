package com.grab.service.channel.saleschannel.internal.adapter.inbound.workflow;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.channel.internal.error.ChannelWorkflowException;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.workflow.mapper.AssertPublicationTargetsWorkflowMapper;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.workflow.mapper.AssertPublicationTargetsWorkflowMapperImpl;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertPublicationTargetsStepRequest;
import com.saleschannel.application.model.read.AssertPublicationTargetsQuery;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.participant.handler.StepCall;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AssertPublicationTargetsStepHandlerTest {

    @Mock
    private QueryBus queryBus;

    private AssertPublicationTargetsStepHandler handler;

    @BeforeEach
    void setUp() {
        AssertPublicationTargetsWorkflowMapper mapper = new AssertPublicationTargetsWorkflowMapperImpl();
        handler = new AssertPublicationTargetsStepHandler(queryBus, mapper);
    }

    @Test
    void invoke_matchingScope_mapsAndDispatchesSingleAssertionQuery() {
        StepCall call = stepCall("merchant-1");
        AssertPublicationTargetsStepRequest request = new AssertPublicationTargetsStepRequest(
                "merchant-1",
                List.of("ch-enabled", "ch-web"),
                List.of("ch-legacy")
        );

        WorkflowUnit result = handler.invoke(request, call);

        assertThat(result).isEqualTo(WorkflowUnit.INSTANCE);
        ArgumentCaptor<AssertPublicationTargetsQuery> captor =
                ArgumentCaptor.forClass(AssertPublicationTargetsQuery.class);
        verify(queryBus).dispatch(captor.capture());
        AssertPublicationTargetsQuery dispatched = captor.getValue();
        assertThat(dispatched.merchantId()).isEqualTo("merchant-1");
        assertThat(dispatched.salesChannelIds()).containsExactly("ch-enabled", "ch-web");
        assertThat(dispatched.unpublishChannelIds()).containsExactly("ch-legacy");
    }

    @Test
    void invoke_mismatchedCallerScope_throwsSealedChannelWorkflowException() {
        StepCall call = stepCall("merchant-1");
        AssertPublicationTargetsStepRequest request = new AssertPublicationTargetsStepRequest(
                "other-merchant",
                List.of("ch-enabled")
        );

        assertThatThrownBy(() -> handler.invoke(request, call))
                .isInstanceOf(ChannelWorkflowException.class)
                .satisfies(error -> {
                    ChannelWorkflowException exception = (ChannelWorkflowException) error;
                    String code = exception.getMessageSource().code();
                    assertThat(code).isEqualTo("channel.workflow.scope_mismatch");
                });
        verify(queryBus, never()).dispatch(any());
    }

    private static StepCall stepCall(String callerScope) {
        return new StepCall(
                callerScope,
                "exec-1",
                "assert-sales-channels",
                "exec-1:forward:assert-sales-channels",
                "att-1",
                1,
                WorkflowPhase.FORWARD,
                "create-sellable-product",
                1,
                1
        );
    }
}
