package com.grab.service.authorizationserver.config;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;

@Testcontainers(disabledWithoutDocker = true)
public abstract class PostgreSqlTestContainer {

    protected static final PostgreSQLContainer<?> POSTGRESQL = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("authorization")
            .withUsername("authorization")
            .withPassword("authorization");

    protected static synchronized void ensureStarted() {
        if (!POSTGRESQL.isRunning()) {
            POSTGRESQL.start();
        }
    }

    protected static DataSource createIsolatedDataSource(String schema) {
        ensureStarted();
        DriverManagerDataSource baseDataSource = new DriverManagerDataSource(
                POSTGRESQL.getJdbcUrl(),
                POSTGRESQL.getUsername(),
                POSTGRESQL.getPassword()
        );
        JdbcTemplate root = new JdbcTemplate(baseDataSource);
        root.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        root.execute("CREATE SCHEMA " + schema);
        String jdbcUrl = POSTGRESQL.getJdbcUrl();
        String separator = jdbcUrl.contains("?") ? "&" : "?";
        String schemaUrl = jdbcUrl + separator + "currentSchema=" + schema;
        return new DriverManagerDataSource(schemaUrl, POSTGRESQL.getUsername(), POSTGRESQL.getPassword());
    }
}
