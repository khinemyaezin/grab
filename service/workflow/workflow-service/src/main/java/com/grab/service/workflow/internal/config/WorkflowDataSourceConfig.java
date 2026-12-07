package com.grab.service.workflow.internal.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
public class WorkflowDataSourceConfig {

    @Bean("workflowsDataSourceProperties")
    @ConfigurationProperties("workflows.datasource")
    public DataSourceProperties workflowsDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean(name = {"workflowsDataSource", "workflowDataSource"})
    @ConfigurationProperties("workflows.datasource.hikari")
    public HikariDataSource workflowsDataSource(
            @Qualifier("workflowsDataSourceProperties") DataSourceProperties properties,
            Environment environment
    ) {
        if (environment.acceptsProfiles(Profiles.of("prod"))) {
            requireProductionProperty(environment, properties.getUrl(),
                    "WORKFLOW_DB_URL", "WORKFLOWS_DB_URL", "WORKFLOWS_DATASOURCE_URL");
            requireProductionProperty(environment, properties.getUsername(),
                    "WORKFLOW_DB_USERNAME", "WORKFLOWS_DATASOURCE_USERNAME");
            requireProductionProperty(environment, properties.getPassword(),
                    "WORKFLOW_DB_PASSWORD", "WORKFLOWS_DATASOURCE_PASSWORD");
        }
        return properties.initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }

    private static void requireProductionProperty(
            Environment environment,
            String boundValue,
            String... keys
    ) {
        if (StringUtils.hasText(boundValue)) {
            return;
        }
        for (String key : keys) {
            if (StringUtils.hasText(environment.getProperty(key))) {
                return;
            }
        }
        String primaryKey = keys[0];
        throw new IllegalStateException("Production requires " + primaryKey);
    }
}
