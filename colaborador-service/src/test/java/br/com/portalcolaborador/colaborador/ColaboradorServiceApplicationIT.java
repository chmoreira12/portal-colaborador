package br.com.portalcolaborador.colaborador;

import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import javax.sql.DataSource;

import br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa;
import br.com.portalcolaborador.colaborador.pessoa.entity.Pessoa;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;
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

    @Nested
    class PessoaPersistence {

        private final List<UUID> pessoasCriadas = new ArrayList<>();
        private final List<UUID> setoresCriados = new ArrayList<>();

        @AfterEach
        void removeTestRecords() {
            inTransaction(entityManager -> {
                for (var id : pessoasCriadas) {
                    entityManager.createQuery("delete from Pessoa p where p.id = :id")
                            .setParameter("id", id).executeUpdate();
                }
                for (var id : setoresCriados) {
                    entityManager.createQuery("delete from Setor s where s.id = :id")
                            .setParameter("id", id).executeUpdate();
                }
                return null;
            });
        }

        @Test
        void shouldApplyBothRealMigrations() throws Exception {
            assertThat(flyway.info().pending()).isEmpty();
            var scripts = new ArrayList<String>();
            try (var connection = dataSource.getConnection();
                 var statement = connection.prepareStatement("""
                         SELECT script FROM flyway_schema_history
                         WHERE version IN ('1', '2') AND success = true
                         """);
                 var result = statement.executeQuery()) {
                while (result.next()) {
                    scripts.add(result.getString("script"));
                }
            }
            assertThat(scripts).containsExactlyInAnyOrder("V1__criar_setores.sql", "V2__criar_pessoas.sql");
        }

        @Test
        void shouldRoundTripColaboradorAndLoadSetorLazily() {
            var setor = persistSetor();
            var beforeCreation = Instant.now();
            var id = persist(novaPessoa(PapelPessoa.COLABORADOR, setor));
            var afterCreation = Instant.now();

            inTransaction(entityManager -> {
                var stored = entityManager.find(Pessoa.class, id);
                assertThat(stored.getId().version()).isEqualTo(4);
                assertThat(stored.getNome()).isEqualTo("Pessoa de Teste");
                assertThat(stored.getCpf()).isEqualTo("12345678909");
                assertThat(stored.getEmailCorporativo()).isEqualTo("pessoa@exemplo.invalid");
                assertThat(stored.getMatricula()).isEqualTo("0001-A_");
                assertThat(stored.getCargo()).isEqualTo("Analista");
                assertThat(stored.getDataAdmissao()).isEqualTo(LocalDate.of(2026, 1, 15));
                assertThat(stored.getTelefone()).isEqualTo("+5511999990000");
                assertThat(stored.getSituacao()).isEqualTo(SituacaoPessoa.ATIVO);
                assertThat(stored.getPapel()).isEqualTo(PapelPessoa.COLABORADOR);
                assertThat(stored.getCriadoEm()).isBetween(beforeCreation.minusNanos(1000),
                        afterCreation.plusNanos(1000));
                var persistenceUnitUtil = entityManagerFactory.getPersistenceUnitUtil();
                assertThat(persistenceUnitUtil.isLoaded(stored, "setor")).isFalse();
                assertThat(persistenceUnitUtil.getIdentifier(stored.getSetor())).isEqualTo(setor.getId());
                assertThat(stored.getSetor().getNome()).isEqualTo("Setor de teste");
                assertThat(persistenceUnitUtil.isLoaded(stored, "setor")).isTrue();
                return null;
            });
        }

        @Test
        void shouldPersistGerenteWithAndWithoutSetor() {
            var semSetor = novaPessoa(PapelPessoa.GERENTE, null);
            semSetor.setTelefone(null);
            var semSetorId = persist(semSetor);
            var setor = persistSetor();
            var comSetor = novaPessoa(PapelPessoa.GERENTE, setor);
            comSetor.setCpf("98765432100");
            comSetor.setMatricula("0002");
            comSetor.setEmailCorporativo("outro@exemplo.invalid");
            var comSetorId = persist(comSetor);

            assertThat(load(semSetorId).getSetor()).isNull();
            assertThat(load(semSetorId).getTelefone()).isNull();
            inTransaction(entityManager -> {
                var stored = entityManager.find(Pessoa.class, comSetorId);
                assertThat(stored.getPapel()).isEqualTo(PapelPessoa.GERENTE);
                assertThat(stored.getSetor().getNome()).isEqualTo(setor.getNome());
                return null;
            });
        }

        @Test
        void shouldRejectColaboradorWithoutSetor() {
            assertThatThrownBy(() -> persist(novaPessoa(PapelPessoa.COLABORADOR, null)))
                    .isInstanceOf(PersistenceException.class)
                    .hasMessageContaining("ck_pessoas_setor_obrigatorio");
        }

        @Test
        void shouldEnforceSetorReferentialIntegrity() throws Exception {
            var row = validRow();
            row[6] = UUID.randomUUID();
            assertRejectedRow(row, "23503");

            var setor = persistSetor();
            persist(novaPessoa(PapelPessoa.COLABORADOR, setor));
            assertThatThrownBy(() -> inTransaction(entityManager ->
                    entityManager.createQuery("delete from Setor s where s.id = :id")
                            .setParameter("id", setor.getId()).executeUpdate()))
                    .isInstanceOf(PersistenceException.class)
                    .hasMessageContaining("fk_pessoas_setor");
        }

        @Test
        void shouldEnforceGlobalUniquenessAcrossRoles() {
            persist(novaPessoa(PapelPessoa.GERENTE, null));
            var setor = persistSetor();
            for (var field : List.of("cpf", "matricula", "email_corporativo")) {
                var duplicate = novaPessoa(PapelPessoa.COLABORADOR, setor);
                duplicate.setCpf("98765432100");
                duplicate.setMatricula("0002");
                duplicate.setEmailCorporativo("outro@exemplo.invalid");
                switch (field) {
                    case "cpf" -> duplicate.setCpf(" 123.456.789-09 ");
                    case "matricula" -> duplicate.setMatricula(" 0001-a_ ");
                    case "email_corporativo" -> duplicate.setEmailCorporativo(" PESSOA@EXEMPLO.INVALID ");
                    default -> throw new IllegalArgumentException("Campo de teste desconhecido");
                }
                assertThatThrownBy(() -> persist(duplicate))
                        .isInstanceOf(PersistenceException.class)
                        .hasMessageContaining("uk_pessoas_" + field);
            }
        }

        @Test
        void shouldKeepIntegrationVersionIndependentAndPreserveImmutableAttributes() {
            var id = persist(novaPessoa(PapelPessoa.GERENTE, null));
            var original = load(id);
            assertThat(original.getVersao()).isZero();
            assertThat(original.getVersaoIntegracao()).isEqualTo(1L);

            for (int update = 1; update <= 2; update++) {
                var nome = "Pessoa atualizada " + update;
                inTransaction(entityManager -> {
                    var pessoa = entityManager.find(Pessoa.class, id);
                    pessoa.setNome(nome);
                    pessoa.setCpf("987.654.321-00");
                    pessoa.setEmailCorporativo(" ATUALIZADA@EXEMPLO.INVALID ");
                    pessoa.setMatricula(" 0003-b ");
                    pessoa.setCargo(" Cargo atualizado ");
                    pessoa.setDataAdmissao(LocalDate.of(2025, 12, 1));
                    pessoa.setTelefone(null);
                    pessoa.setSituacao(SituacaoPessoa.INATIVO);
                    return null;
                });
            }

            var updated = load(id);
            assertThat(updated.getId()).isEqualTo(id);
            assertThat(updated.getPapel()).isEqualTo(original.getPapel());
            assertThat(updated.getCriadoEm()).isEqualTo(original.getCriadoEm());
            assertThat(updated.getVersao()).isEqualTo(2L);
            assertThat(updated.getVersaoIntegracao()).isEqualTo(1L);
            assertThat(updated.getNome()).isEqualTo("Pessoa atualizada 2");
            assertThat(updated.getCpf()).isEqualTo("98765432100");
            assertThat(updated.getEmailCorporativo()).isEqualTo("atualizada@exemplo.invalid");
            assertThat(updated.getMatricula()).isEqualTo("0003-B");
            assertThat(updated.getCargo()).isEqualTo("Cargo atualizado");
            assertThat(updated.getDataAdmissao()).isEqualTo(LocalDate.of(2025, 12, 1));
            assertThat(updated.getTelefone()).isNull();
            assertThat(updated.getSituacao()).isEqualTo(SituacaoPessoa.INATIVO);
        }

        @Test
        void shouldRejectNullMandatoryColumnsInPostgresql() throws Exception {
            for (var column : List.of(0, 1, 2, 3, 4, 5, 7, 9, 10, 11, 12, 13)) {
                var row = validRow();
                row[column] = null;
                assertRejectedRow(row, "23502");
            }
        }

        @Test
        void shouldEnforceCanonicalFormsAndVersionConstraintsInPostgresql() throws Exception {
            var invalidValues = new Object[][] {
                    {1, " ", "23514"}, {1, "N".repeat(151), "22001"},
                    {2, "123.456.789", "23514"}, {2, "1234567890", "23514"},
                    {3, "PESSOA@EXEMPLO.INVALID", "23514"}, {3, " ", "23514"},
                    {3, "e".repeat(255), "22001"},
                    {4, "matricula", "23514"}, {4, "M!", "23514"},
                    {4, "M".repeat(41), "22001"},
                    {5, " ", "23514"}, {5, "C".repeat(101), "22001"},
                    {8, "11999990000", "23514"}, {8, "+012345", "23514"}, {8, "", "23514"},
                    {9, "OUTRO", "23514"}, {10, "OUTRO", "23514"},
                    {12, -1L, "23514"}, {13, 0L, "23514"}
            };
            for (var invalidValue : invalidValues) {
                var row = validRow();
                row[(Integer) invalidValue[0]] = invalidValue[1];
                assertRejectedRow(row, (String) invalidValue[2]);
            }
        }

        private Pessoa novaPessoa(PapelPessoa papel, Setor setor) {
            // Dados sintéticos; CPF sem validação semântica neste incremento.
            return new Pessoa(" Pessoa de Teste ", " 123.456.789-09 ", " Pessoa@Exemplo.Invalid ",
                    " 0001-a_ ", " Analista ", setor, LocalDate.of(2026, 1, 15),
                    "+5511999990000", SituacaoPessoa.ATIVO, papel);
        }

        private Setor persistSetor() {
            var setor = new Setor("Setor de teste", "PESSOAS", null, SituacaoSetor.ATIVO);
            inTransaction(entityManager -> {
                entityManager.persist(setor);
                return null;
            });
            setoresCriados.add(setor.getId());
            return setor;
        }

        private UUID persist(Pessoa pessoa) {
            var id = inTransaction(entityManager -> {
                entityManager.persist(pessoa);
                entityManager.flush();
                return pessoa.getId();
            });
            pessoasCriadas.add(id);
            return id;
        }

        private Pessoa load(UUID id) {
            return inTransaction(entityManager -> entityManager.find(Pessoa.class, id));
        }

        private Object[] validRow() {
            return new Object[] {UUID.randomUUID(), "Pessoa SQL", "12345678909", "sql@exemplo.invalid",
                    "SQL", "Analista", null, LocalDate.of(2026, 1, 15), null, "ATIVO", "GERENTE",
                    OffsetDateTime.now(ZoneOffset.UTC), 0L, 1L};
        }

        private void assertRejectedRow(Object[] row, String sqlState) throws Exception {
            try (var connection = dataSource.getConnection()) {
                connection.setAutoCommit(false);
                try (var statement = connection.prepareStatement("""
                        INSERT INTO pessoas (id, nome, cpf, email_corporativo, matricula, cargo,
                            setor_id, data_admissao, telefone, situacao, papel, criado_em, versao, versao_integracao)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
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
}
