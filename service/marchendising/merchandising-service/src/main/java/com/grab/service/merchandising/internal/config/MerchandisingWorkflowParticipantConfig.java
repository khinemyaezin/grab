package com.grab.service.merchandising.internal.config;

import com.grab.workflow.infrastructure.participant.WorkflowStepDispatchExecutor;
import com.grab.workflow.infrastructure.participant.WorkflowStepDispatchListener;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;

@Configuration(proxyBeanMethods = false)
public class MerchandisingWorkflowParticipantConfig {

    @Bean("merchandisingWorkflowPayloadCodec")
    public JacksonWorkflowPayloadCodec merchandisingWorkflowPayloadCodec() {
        return new JacksonWorkflowPayloadCodec();
    }

    @Bean("merchandisingWorkflowClock")
    public Clock merchandisingWorkflowClock() {
        return Clock.systemUTC();
    }

    @Bean
    public WorkflowStepDispatchListener merchandisingWorkflowStepDispatchListener(
            List<WorkflowStepDispatchExecutor> executors
    ) {
        return new WorkflowStepDispatchListener(executors);
    }
}
