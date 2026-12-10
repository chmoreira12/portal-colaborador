package br.com.portalcolaborador.colaborador;

import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import javax.sql.DataSource;

import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceException;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.Location;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

    @Nested
    class SetorPersistence {

        private final List<UUID> setoresCriados = new ArrayList<>();

        @AfterEach
        void removeTestRecords() {
            inTransaction(entityManager -> {
                for (var id : setoresCriados) {
                    entityManager.createQuery("delete from Setor s where s.id = :id")
                            .setParameter("id", id)
                            .executeUpdate();
                }
                return null;
            });
        }

        @Test
        void shouldApplyFirstRealMigration() throws Exception {
            assertThat(flyway.info().pending()).isEmpty();
            try (var connection = dataSource.getConnection();
                 var statement = connection.prepareStatement("""
                         SELECT success FROM flyway_schema_history
                         WHERE version = '1' AND script = 'V1__criar_setores.sql'
                         """);
                 var result = statement.executeQuery()) {
                assertThat(result.next()).isTrue();
                assertThat(result.getBoolean("success")).isTrue();
                assertThat(result.next()).isFalse();
            }
        }

        @Test
        void shouldGenerateUuidAndRoundTripNormalizedAttributes() {
            var beforeCreation = Instant.now();
            var id = persist(new Setor(" Tecnologia da Informação ", " ti-01_ ",
                    " Infraestrutura e sistemas ", SituacaoSetor.INATIVO));
            var afterCreation = Instant.now();

            assertThat(id.version()).isEqualTo(4);
            var stored = load(id);
            assertThat(stored.getId()).isEqualTo(id);
            assertThat(stored.getNome()).isEqualTo("Tecnologia da Informação");
            assertThat(stored.getSigla()).isEqualTo("TI-01_");
            assertThat(stored.getDescricao()).isEqualTo("Infraestrutura e sistemas");
            assertThat(stored.getSituacao()).isEqualTo(SituacaoSetor.INATIVO);
            assertThat(stored.getVersao()).isZero();
            // PostgreSQL armazena microssegundos; os limites não dependem de esperas.
            assertThat(stored.getCriadoEm()).isBetween(beforeCreation.minusNanos(1000),
                    afterCreation.plusNanos(1000));
        }

        @Test
        void shouldAcceptContractLimitsAndNormalizeEmptyDescriptionToNull() {
            var id = persist(new Setor("N".repeat(150), "A".repeat(20),
                    "D".repeat(500), SituacaoSetor.ATIVO));
            var stored = load(id);
            assertThat(stored.getNome()).hasSize(150);
            assertThat(stored.getSigla()).hasSize(20);
            assertThat(stored.getDescricao()).hasSize(500);

            var withoutDescription = persist(new Setor("Sem descrição", "SD", " \t ",
                    SituacaoSetor.ATIVO));
            assertThat(load(withoutDescription).getDescricao()).isNull();
        }

        @Test
        void shouldRejectDuplicateNormalizedSigla() {
            var id = persist(new Setor("Primeiro", " ti ", null, SituacaoSetor.ATIVO));

            assertThatThrownBy(() -> persist(new Setor("Segundo", "Ti", null, SituacaoSetor.INATIVO)))
                    .isInstanceOf(PersistenceException.class)
                    .hasMessageContaining("uk_setores_sigla");
            assertThat(load(id).getNome()).isEqualTo("Primeiro");
        }

        @Test
        void shouldRejectNullMandatoryColumnsInPostgresql() throws Exception {
            // SQL direto comprova NOT NULL sem a proteção prévia do Bean Validation.
            for (var column : List.of(0, 1, 2, 4, 5, 6)) {
                var row = validRow();
                row[column] = null;
                assertRejectedRow(row, "23502");
            }
        }

        @Test
        void shouldEnforceFormatsLimitsAndCheckConstraintsInPostgresql() throws Exception {
            var invalidValues = new Object[][] {
                    {1, " ", "23514"},
                    {1, "\t", "23514"},
                    {1, " Nome ", "23514"},
                    {1, "N".repeat(151), "22001"},
                    {2, "ti", "23514"},
                    {2, "", "23514"},
                    {2, "TÍ", "23514"},
                    {2, "TI!", "23514"},
                    {2, "A".repeat(21), "22001"},
                    {3, "", "23514"},
                    {3, " descrição ", "23514"},
                    {3, "D".repeat(501), "22001"},
                    {4, "OUTRO", "23514"},
                    {6, -1L, "23514"}
            };
            for (var invalidValue : invalidValues) {
                var row = validRow();
                row[(Integer) invalidValue[0]] = invalidValue[1];
                assertRejectedRow(row, (String) invalidValue[2]);
            }
        }

        @Test
        void shouldPreserveCreationTimeAndIncrementVersionWhenUpdating() {
            var id = persist(new Setor("Original", "OR", null, SituacaoSetor.ATIVO));
            var original = load(id);

            inTransaction(entityManager -> {
                var setor = entityManager.find(Setor.class, id);
                setor.setNome(" Atualizado ");
                setor.setSigla(" at ");
                setor.setDescricao(" Descrição atualizada ");
                setor.setSituacao(SituacaoSetor.INATIVO);
                return null;
            });

            var updated = load(id);
            assertThat(updated.getId()).isEqualTo(id);
            assertThat(updated.getNome()).isEqualTo("Atualizado");
            assertThat(updated.getSigla()).isEqualTo("AT");
            assertThat(updated.getDescricao()).isEqualTo("Descrição atualizada");
            assertThat(updated.getSituacao()).isEqualTo(SituacaoSetor.INATIVO);
            assertThat(updated.getCriadoEm()).isEqualTo(original.getCriadoEm());
            assertThat(updated.getVersao()).isEqualTo(original.getVersao() + 1);
        }

        @Test
        void shouldRejectStaleUpdateUsingIndependentTransactions() {
            var id = persist(new Setor("Original", "OPT", null, SituacaoSetor.ATIVO));
            var original = load(id);

            try (var first = entityManagerFactory.createEntityManager();
                 var second = entityManagerFactory.createEntityManager()) {
                var firstTransaction = first.getTransaction();
                var secondTransaction = second.getTransaction();
                try {
                    firstTransaction.begin();
                    secondTransaction.begin();
                    var firstCopy = first.find(Setor.class, id);
                    var staleCopy = second.find(Setor.class, id);

                    firstCopy.setNome("Primeira atualização");
                    firstTransaction.commit();

                    staleCopy.setNome("Atualização obsoleta");
                    assertThatThrownBy(second::flush).isInstanceOf(OptimisticLockException.class);
                } finally {
                    if (firstTransaction.isActive()) {
                        firstTransaction.rollback();
                    }
                    if (secondTransaction.isActive()) {
                        secondTransaction.rollback();
                    }
                }
            }

            var stored = load(id);
            assertThat(stored.getNome()).isEqualTo("Primeira atualização");
            assertThat(stored.getVersao()).isEqualTo(original.getVersao() + 1);
            assertThat(stored.getCriadoEm()).isEqualTo(original.getCriadoEm());
        }

        private UUID persist(Setor setor) {
            var id = inTransaction(entityManager -> {
                entityManager.persist(setor);
                entityManager.flush();
                return setor.getId();
            });
            setoresCriados.add(id);
            return id;
        }

        private Setor load(UUID id) {
            return inTransaction(entityManager -> entityManager.find(Setor.class, id));
        }

        private <T> T inTransaction(Function<EntityManager, T> operation) {
            try (var entityManager = entityManagerFactory.createEntityManager()) {
                var transaction = entityManager.getTransaction();
                try {
                    transaction.begin();
                    var result = operation.apply(entityManager);
                    transaction.commit();
                    return result;
                } finally {
                    if (transaction.isActive()) {
                        transaction.rollback();
                    }
                }
            }
        }

        private Object[] validRow() {
            return new Object[] {UUID.randomUUID(), "Setor", "SQL", null, "ATIVO",
                    OffsetDateTime.now(ZoneOffset.UTC), 0L};
        }

        private void assertRejectedRow(Object[] row, String sqlState) throws Exception {
            try (var connection = dataSource.getConnection()) {
                connection.setAutoCommit(false);
                try (var statement = connection.prepareStatement("""
                        INSERT INTO setores (id, nome, sigla, descricao, situacao, criado_em, versao)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """)) {
                    for (int index = 0; index < row.length; index++) {
                        statement.setObject(index + 1, row[index]);
                    }
                    assertThatThrownBy(statement::executeUpdate)
                            .isInstanceOfSatisfying(SQLException.class,
                                    exception -> assertThat(exception.getSQLState()).isEqualTo(sqlState));
                } finally {
                    connection.rollback();
                }
            }
        }
    }
}
