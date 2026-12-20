package com.grab.service.workflow.internal.config;

import com.grab.security.adapter.security.InternalHttpPublicRoutes;
import com.grab.security.core.ScopeDeclaration;
import com.grab.security.core.scope.ScopeHierarchyGraph;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class WorkflowAuthorizationConfig {

    @Bean
    public ScopeHierarchyGraph workflowScopeHierarchyGraph() {
        List<ScopeDeclaration> declarations = List.of();
        return ScopeHierarchyGraph.fromDeclarations(declarations);
    }

    @Bean
    public InternalHttpPublicRoutes workflowPublicRoutes() {
        return InternalHttpPublicRoutes.of("/internal/v1/workflows/signals/**");
    }
}
