package br.com.portalcolaborador.identidade;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Testcontainers
class IdentidadeServiceApplicationIT {
    @Container @ServiceConnection static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.7");
    @Autowired DataSource dataSource;
    @Autowired Flyway flyway;
    @Autowired Environment env;
    @Autowired MockMvc mvc;
    @Test void shouldStartWithIndependentPostgresAndUtcSession() throws Exception {
        try(var connection=dataSource.getConnection();var statement=connection.createStatement();var rs=statement.executeQuery("SHOW TIME ZONE")) {
            assertThat(rs.next()).isTrue();assertThat(rs.getString(1)).isEqualTo("UTC");
        }
        assertThat(flyway.getConfiguration().isCleanDisabled()).isTrue();
        assertThat(flyway.getConfiguration().isBaselineOnMigrate()).isFalse();
        assertThat(env.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(env.getProperty("spring.jpa.open-in-view",Boolean.class)).isFalse();
    }
    @Test void shouldExposeOnlyNativeHealthWithoutSensitiveDetails() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.details").doesNotExist()).andExpect(jsonPath("$.components").doesNotExist());
        for(var path:java.util.List.of("/actuator","/actuator/env","/actuator/beans","/actuator/metrics","/actuator/loggers",
                "/actuator/mappings","/actuator/info","/v3/api-docs","/swagger-ui/index.html","/api/v1/contas")) {
            mvc.perform(get(path)).andExpect(status().isNotFound());
        }
        assertThat(env.getProperty("management.endpoints.jmx.exposure.exclude")).isEqualTo("*");
    }
}
