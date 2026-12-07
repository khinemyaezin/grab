package com.grab.service.workflow.internal.config;

import com.grab.workflow.infrastructure.config.WorkflowInfraConfig;
import jakarta.persistence.EntityManagerFactory;
import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import java.util.HashMap;
import java.util.Map;
import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
@EnableJpaRepositories(
        basePackages = "com.grab.workflow.infrastructure.repository.jpa",
        entityManagerFactoryRef = "workflowsEntityManagerFactory",
        transactionManagerRef = "workflowsTransactionManager"
)
@EnableTransactionManagement
@Import({WorkflowInfraConfig.class, WorkflowModuleOutboxConfig.class})
public class WorkflowModuleDataSourceConfig {

    @Bean(name = "workflowsFlyway", initMethod = "migrate")
    public Flyway workflowsFlyway(
            @Qualifier("workflowsDataSource") DataSource dataSource,
            @Value("${workflows.flyway.default-schema:workflows}") String schema,
            @Value("${workflows.flyway.locations:classpath:db/migration/workflows}") String locations,
            @Value("${workflows.flyway.table:flyway_schema_history}") String table
    ) {
        return Flyway.configure()
                .dataSource(dataSource)
                .schemas(schema)
                .defaultSchema(schema)
                .table(table)
                .locations(locations)
                .baselineOnMigrate(false)
                .cleanDisabled(true)
                .load();
    }

    @Bean("workflowsEntityManagerFactory")
    @DependsOn("workflowsFlyway")
    public LocalContainerEntityManagerFactoryBean workflowsEntityManagerFactory(
            @Qualifier("workflowsDataSource") DataSource dataSource,
            @Value("${workflows.jpa.hibernate.dialect:org.hibernate.dialect.PostgreSQLDialect}") String dialect,
            @Value("${workflows.jpa.hibernate.hbm2ddl.auto:validate}") String hbm2ddlAuto,
            @Value("${workflows.jpa.hibernate.show_sql:false}") String showSql,
            @Value("${workflows.jpa.hibernate.format_sql:false}") String formatSql,
            @Value("${workflows.jpa.hibernate.default_schema:${workflows.flyway.default-schema:workflows}}") String defaultSchema
    ) {
        HibernateJpaVendorAdapter vendorAdapter = new HibernateJpaVendorAdapter();
        LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
        factory.setJpaVendorAdapter(vendorAdapter);
        factory.setPackagesToScan(
                "com.grab.workflow.infrastructure.entity",
                "com.grab.workflow.infrastructure.outbox"
        );
        factory.setDataSource(dataSource);
        factory.setPersistenceUnitName("workflows");

        Map<String, Object> properties = new HashMap<>();
        properties.put("hibernate.dialect", dialect);
        properties.put("hibernate.hbm2ddl.auto", hbm2ddlAuto);
        properties.put("hibernate.show_sql", showSql);
        properties.put("hibernate.format_sql", formatSql);
        properties.put("hibernate.default_schema", defaultSchema);
        factory.setJpaPropertyMap(properties);

        return factory;
    }

    @Bean("workflowsTransactionManager")
    public PlatformTransactionManager workflowsTransactionManager(
            @Qualifier("workflowsEntityManagerFactory") EntityManagerFactory entityManagerFactory
    ) {
        return new JpaTransactionManager(entityManagerFactory);
    }
}
