package com.grab.service.channel.saleschannel.internal.config;

import com.grab.framework.event.DomainEventProducer;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.workflow.AssertPublicationTargetsStepHandler;
import com.grab.workflow.infrastructure.participant.WorkflowStepDispatchExecutor;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import io.workflow.domain.participant.receipt.WorkflowStepReceiptRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.util.List;

@Configuration(proxyBeanMethods = false)
public class SalesChannelWorkflowParticipantConfig {

    @Bean("salesChannelWorkflowStepDispatchExecutor")
    public WorkflowStepDispatchExecutor salesChannelWorkflowStepDispatchExecutor(
            AssertPublicationTargetsStepHandler assertPublicationTargets,
            @Qualifier("salesChannelTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("salesChannelWorkflowStepReceiptRepository") WorkflowStepReceiptRepository receiptRepository,
            @Qualifier("salesChannelDomainEventProducer") DomainEventProducer domainEventProducer,
            @Qualifier("channelWorkflowPayloadCodec") JacksonWorkflowPayloadCodec payloadCodec,
            @Qualifier("channelWorkflowClock") Clock clock
    ) {
        List<WorkflowStepHandler<?, ?>> handlers = List.of(assertPublicationTargets);
        return new WorkflowStepDispatchExecutor(
                "saleschannel",
                handlers,
                transactionManager,
                receiptRepository,
                domainEventProducer,
                payloadCodec,
                clock
        );
    }
}
