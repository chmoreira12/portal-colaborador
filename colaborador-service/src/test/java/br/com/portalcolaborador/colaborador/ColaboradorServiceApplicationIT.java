package br.com.portalcolaborador.colaborador;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import javax.sql.DataSource;

import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManagerFactory;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.Location;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.jpa.autoconfigure.JpaProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class ColaboradorServiceApplicationIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.7");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private Environment environment;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private Flyway flyway;

    @Autowired
    private JpaProperties jpaProperties;

    @Test
    void shouldExposeOnlyHealthStatusAndNativeGroupsWhenHealthy() throws Exception {
        mvc.perform(get("/actuator/health").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"status\":\"UP\",\"groups\":[\"liveness\",\"readiness\"]}",
                        JsonCompareMode.LENIENT))
                .andExpect(jsonPath("$", aMapWithSize(2)))
                .andExpect(jsonPath("$.details").doesNotExist())
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test
    void shouldExposeHealthyNativeProbesWithoutInternalDetails() throws Exception {
        for (var path : List.of("/actuator/health/liveness", "/actuator/health/readiness")) {
            mvc.perform(get(path).accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(content().json("{\"status\":\"UP\"}", JsonCompareMode.STRICT));
        }
    }

    @Test
    void shouldNotExposeDiscoveryOrOtherActuatorEndpoints() throws Exception {
        for (var path : List.of("/actuator", "/actuator/env", "/actuator/beans", "/actuator/loggers",
                "/actuator/metrics", "/actuator/mappings", "/actuator/info")) {
            mvc.perform(get(path)).andExpect(status().isNotFound());
        }
    }

    @Test
    void shouldExcludeAllJmxEndpoints() {
        assertThat(environment.getProperty("management.endpoints.jmx.exposure.exclude")).isEqualTo("*");
    }

    @Test
    void shouldConfigureHibernateJdbcTimeZoneAsUtc() {
        var sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
        assertThat(sessionFactory.getSessionFactoryOptions().getJdbcTimeZone().getID())
                .isEqualTo("UTC");
    }

    @Test
    void shouldInitializePostgresqlSessionInUtc() throws Exception {
        assertThat(dataSource.unwrap(HikariDataSource.class).getConnectionInitSql())
                .isEqualTo("SET TIME ZONE 'UTC'");

        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement();
             var result = statement.executeQuery("SHOW TIME ZONE")) {
            assertThat(result.next()).isTrue();
            assertThat(result.getString(1)).isEqualTo("UTC");
        }
    }

    @Test
    void shouldPreserveInstantThroughPostgresqlTimestampWithTimeZone() throws Exception {
        var expected = Instant.parse("2026-12-07T00:30:45.123456Z");
        var jdbcValue = expected.atOffset(ZoneOffset.ofHours(-3));

        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("SELECT CAST(? AS TIMESTAMP WITH TIME ZONE)")) {
            statement.setObject(1, jdbcValue);

            try (var result = statement.executeQuery()) {
                assertThat(result.next()).isTrue();
                assertThat(result.getMetaData().getColumnTypeName(1)).isEqualTo("timestamptz");
                assertThat(result.getObject(1, OffsetDateTime.class).toInstant()).isEqualTo(expected);
            }
        }
    }

    @Test
    void shouldApplyFlywayAndHibernateSafetyConfiguration() {
        var configuration = flyway.getConfiguration();
        assertThat(configuration.getLocations())
                .extracting(Location::getDescriptor)
                .containsExactly("classpath:db/migration");
        assertThat(configuration.isValidateOnMigrate()).isTrue();
        assertThat(configuration.isCleanDisabled()).isTrue();
        assertThat(configuration.isBaselineOnMigrate()).isFalse();

        assertThat(entityManagerFactory.getProperties())
                .containsEntry("hibernate.hbm2ddl.auto", "validate");
        assertThat(jpaProperties.getOpenInView()).isFalse();
    }

    @Test
    void shouldApplyConfiguredHikariPoolParameters() throws Exception {
        assertThat(dataSource).isInstanceOf(HikariDataSource.class);
        var pool = dataSource.unwrap(HikariDataSource.class);

        assertThat(pool.getPoolName()).isEqualTo("colaborador-pool");
        assertThat(pool.getMaximumPoolSize()).isEqualTo(5);
        assertThat(pool.getMinimumIdle()).isEqualTo(2);
        assertThat(pool.getConnectionTimeout()).isEqualTo(3000L);
        assertThat(pool.getValidationTimeout()).isEqualTo(1000L);
        assertThat(pool.getIdleTimeout()).isEqualTo(600000L);
        assertThat(pool.getMaxLifetime()).isEqualTo(1800000L);
    }

    @Test
    void shouldObtainUsableConnectionAfterReturningPreviousConnection() throws Exception {
        var returnedConnection = dataSource.getConnection();
        try (returnedConnection) {
            assertThat(returnedConnection.isValid(5)).isTrue();
        }
        assertThat(returnedConnection.isClosed()).isTrue();

        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement();
             var result = statement.executeQuery("select 1")) {
            assertThat(result.next()).isTrue();
            assertThat(result.getInt(1)).isEqualTo(1);
        }
    }

    @Test
    void shouldStartContextWithJpaFlywayAndRealPostgresql() throws Exception {
        assertThat(entityManagerFactory.isOpen()).isTrue();
        assertThat(flyway.info().pending()).isEmpty();

        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement();
             var result = statement.executeQuery("select 1, current_setting('server_version')")) {
            assertThat(connection.isValid(5)).isTrue();
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
            assertThat(result.next()).isTrue();
            assertThat(result.getInt(1)).isEqualTo(1);
            assertThat(result.getString(2)).startsWith("18.7");
        }
    }
}
