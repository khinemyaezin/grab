package com.grab.outbox.infrastructure;

import com.grab.outbox.infrastructure.adapter.out.jpa.OutboxRowFactory;
import com.grab.outbox.infrastructure.adapter.out.jpa.claim.ConditionalUpdateClaimStrategy;
import com.grab.outbox.infrastructure.adapter.out.jpa.claim.OutboxClaimStrategy;
import com.grab.outbox.infrastructure.contract.OutboxClaimStrategyContract;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
@ContextConfiguration(classes = ConditionalUpdateClaimPostgresTest.Config.class)
class ConditionalUpdateClaimPostgresTest extends OutboxClaimStrategyContract<ClaimFixture> {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Configuration
    @EnableAutoConfiguration
    @EntityScan(basePackageClasses = ClaimFixture.class)
    static class Config {
    }

    @Override
    protected Class<ClaimFixture> entityType() {
        return ClaimFixture.class;
    }

    @Override
    protected OutboxRowFactory<ClaimFixture> rowFactory() {
        return ClaimFixture::pending;
    }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    }

    @Override
    protected OutboxClaimStrategy strategy() {
        return new ConditionalUpdateClaimStrategy();
    }
}
