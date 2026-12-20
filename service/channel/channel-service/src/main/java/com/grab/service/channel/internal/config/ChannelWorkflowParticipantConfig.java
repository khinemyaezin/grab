package com.grab.service.channel.internal.config;

import com.grab.workflow.infrastructure.participant.WorkflowStepDispatchExecutor;
import com.grab.workflow.infrastructure.participant.WorkflowStepDispatchListener;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;

@Configuration(proxyBeanMethods = false)
public class ChannelWorkflowParticipantConfig {

    @Bean("channelWorkflowPayloadCodec")
    public JacksonWorkflowPayloadCodec channelWorkflowPayloadCodec() {
        return new JacksonWorkflowPayloadCodec();
    }

    @Bean("channelWorkflowClock")
    public Clock channelWorkflowClock() {
        return Clock.systemUTC();
    }

    @Bean
    public WorkflowStepDispatchListener channelWorkflowStepDispatchListener(
            List<WorkflowStepDispatchExecutor> executors
    ) {
        return new WorkflowStepDispatchListener(executors);
    }
}
