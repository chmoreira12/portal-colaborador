package br.com.portalcolaborador.colaborador;

import java.sql.SQLException;
import br.com.portalcolaborador.colaborador.application.ComandosCadastrais;
import br.com.portalcolaborador.colaborador.idempotencia.ContextoComando;
import br.com.portalcolaborador.colaborador.pessoa.dto.*;
import br.com.portalcolaborador.colaborador.pessoa.exception.*;
import br.com.portalcolaborador.colaborador.pessoa.service.PessoaService;
import br.com.portalcolaborador.colaborador.pessoa.repository.PessoaRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import javax.sql.DataSource;

import br.com.portalcolaborador.colaborador.pessoa.entity.PapelPessoa;
import br.com.portalcolaborador.colaborador.pessoa.entity.Pessoa;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;
import br.com.portalcolaborador.colaborador.setor.dto.SetorCreateRequest;
import br.com.portalcolaborador.colaborador.setor.dto.SetorUpdateRequest;
import br.com.portalcolaborador.colaborador.setor.dto.SituacaoRequest;
import br.com.portalcolaborador.colaborador.setor.exception.VersaoDesatualizadaException;
import br.com.portalcolaborador.colaborador.setor.dto.SetorFiltro;
import br.com.portalcolaborador.colaborador.setor.dto.SetorResponse;
import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor;
import br.com.portalcolaborador.colaborador.setor.exception.SiglaDuplicadaException;
import br.com.portalcolaborador.colaborador.setor.exception.ConsultaSetorInvalidaException;
import br.com.portalcolaborador.colaborador.setor.exception.SetorNaoEncontradoException;
import br.com.portalcolaborador.colaborador.setor.repository.SetorRepository;
import br.com.portalcolaborador.colaborador.setor.service.SetorService;
import br.com.portalcolaborador.colaborador.setor.service.SetorPaginacao;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceException;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.Location;
import org.hibernate.SessionFactory;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.jpa.autoconfigure.JpaProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.orm.jpa.EntityManagerFactoryUtils;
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

    @Autowired private org.springframework.context.ApplicationContext applicationContext;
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
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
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

    @Nested
    class CadastroIntegrity {

        private final ConcurrentLinkedQueue<UUID> pessoasCriadas = new ConcurrentLinkedQueue<>();
        private final ConcurrentLinkedQueue<UUID> setoresCriados = new ConcurrentLinkedQueue<>();

        @AfterEach
        void removeTestRecords() {
            inTransaction(entityManager -> {
                entityManager.createNativeQuery("SET LOCAL statement_timeout = '10s'").executeUpdate();
                if (!pessoasCriadas.isEmpty()) {
                    entityManager.createQuery("delete from Pessoa p where p.id in :ids")
                            .setParameter("ids", List.copyOf(pessoasCriadas)).executeUpdate();
                }
                if (!setoresCriados.isEmpty()) {
                    entityManager.createQuery("delete from Setor s where s.id in :ids")
                            .setParameter("ids", List.copyOf(setoresCriados)).executeUpdate();
                }
                return null;
            });
        }

        @Test
        void shouldRejectOneConcurrentSetorWithSameNormalizedSigla() throws Exception {
            var attempts = race(
                    entityManager -> persistSetor(entityManager, " cc-01 "),
                    entityManager -> persistSetor(entityManager, "cC-01"));
            var committed = assertUniqueCommit(attempts, "uk_setores_sigla");

            inTransaction(entityManager -> {
                var stored = entityManager.createQuery("select s from Setor s where s.sigla = :sigla", Setor.class)
                        .setParameter("sigla", "CC-01").getResultList();
                assertThat(stored).singleElement().satisfies(setor -> {
                    assertThat(setor.getId()).isEqualTo(committed.id());
                    assertThat(setor.getSigla()).isEqualTo("CC-01");
                    assertThat(setor.getVersao()).isZero();
                });
                return null;
            });
        }

        @Test
        void shouldRejectOneConcurrentPessoaWithSameCpfAcrossRoles() throws Exception {
            assertPessoaUniqueness("cpf", "uk_pessoas_cpf");
        }

        @Test
        void shouldRejectOneConcurrentPessoaWithSameMatriculaAcrossRoles() throws Exception {
            assertPessoaUniqueness("matricula", "uk_pessoas_matricula");
        }

        @Test
        void shouldRejectOneConcurrentPessoaWithSameEmailAcrossRoles() throws Exception {
            assertPessoaUniqueness("emailCorporativo", "uk_pessoas_email_corporativo");
        }

        @Test
        void shouldRejectOneConcurrentPessoaUpdateWithStaleVersion() throws Exception {
            var id = inTransaction(entityManager -> persistPessoa(entityManager,
                    novaPessoa(PapelPessoa.GERENTE, null)));
            var original = inTransaction(entityManager -> entityManager.find(Pessoa.class, id));

            var attempts = race(entityManager -> {
                entityManager.find(Pessoa.class, id).setNome("Atualização A");
                return id;
            }, entityManager -> {
                entityManager.find(Pessoa.class, id).setNome("Atualização B");
                return id;
            });
            var committed = assertSingleCommit(attempts);
            var rejected = attempts.stream().filter(attempt -> attempt.failure() != null).findFirst().orElseThrow();
            assertThat(rejected.failure()).isInstanceOf(OptimisticLockException.class);
            var expectedName = committed.equals(attempts.getFirst()) ? "Atualização A" : "Atualização B";

            inTransaction(entityManager -> {
                var stored = entityManager.find(Pessoa.class, id);
                assertThat(stored.getNome()).isEqualTo(expectedName);
                assertThat(stored.getVersao()).isEqualTo(original.getVersao() + 1);
                assertThat(stored.getVersaoIntegracao()).isEqualTo(1L);
                assertThat(stored.getCriadoEm()).isEqualTo(original.getCriadoEm());
                assertThat(stored.getPapel()).isEqualTo(original.getPapel());
                return null;
            });
        }

        @Test
        void shouldMigrateIsolatedSchemaFromV1ToV2PreservingExistingSetor() throws Exception {
            var sharedVersion = flyway.info().current().getVersion().getVersion();
            // Somente identificador gerado pelo teste; nunca recebe entrada externa.
            var schema = "m0201_evolucao_" + UUID.randomUUID().toString().replace("-", "");
            var id = UUID.randomUUID();
            var createdAt = OffsetDateTime.parse("2026-12-10T10:15:30Z");
            try {
                migrations(schema, "1").migrate();
                assertThat(appliedVersions(schema)).containsExactly("1");

                try (var connection = dataSource.getConnection()) {
                    connection.setAutoCommit(false);
                    try (var statement = connection.prepareStatement("INSERT INTO " + schema + ".setores "
                            + "(id, nome, sigla, descricao, situacao, criado_em, versao) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                        statement.setObject(1, id);
                        statement.setString(2, "Setor anterior à V2");
                        statement.setString(3, "EVOL-V1");
                        statement.setString(4, "Registro da versão 1");
                        statement.setString(5, "ATIVO");
                        statement.setObject(6, createdAt);
                        statement.setLong(7, 7L);
                        statement.executeUpdate();
                        connection.commit();
                    } finally {
                        connection.rollback();
                    }
                }

                migrations(schema, "2").migrate();
                assertThat(appliedVersions(schema)).containsExactly("1", "2");
                try (var connection = dataSource.getConnection();
                     var statement = connection.prepareStatement("SELECT * FROM " + schema + ".setores WHERE id = ?")) {
                    statement.setObject(1, id);
                    try (var result = statement.executeQuery()) {
                        assertThat(result.next()).isTrue();
                        assertThat(result.getObject("id", UUID.class)).isEqualTo(id);
                        assertThat(result.getString("nome")).isEqualTo("Setor anterior à V2");
                        assertThat(result.getString("sigla")).isEqualTo("EVOL-V1");
                        assertThat(result.getString("descricao")).isEqualTo("Registro da versão 1");
                        assertThat(result.getString("situacao")).isEqualTo("ATIVO");
                        assertThat(result.getObject("criado_em", OffsetDateTime.class).toInstant())
                                .isEqualTo(createdAt.toInstant());
                        assertThat(result.getLong("versao")).isEqualTo(7L);
                        assertThat(result.next()).isFalse();
                    }
                }
                try (var connection = dataSource.getConnection();
                     var statement = connection.prepareStatement("SELECT to_regclass(?)")) {
                    statement.setString(1, schema + ".pessoas");
                    try (var result = statement.executeQuery()) {
                        assertThat(result.next()).isTrue();
                        assertThat(result.getString(1)).isEqualTo(schema + ".pessoas");
                    }
                }
                assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo(sharedVersion);
            } finally {
                try (var connection = dataSource.getConnection();
                     var statement = connection.createStatement()) {
                    statement.setQueryTimeout(10);
                    statement.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
                }
            }
        }

        private void assertPessoaUniqueness(String property, String constraint) throws Exception {
            var setorId = inTransaction(entityManager -> persistSetor(entityManager, "CC-PESSOA"));
            var attempts = race(entityManager -> persistPessoa(entityManager,
                    novaPessoa(PapelPessoa.GERENTE, null)), entityManager -> {
                var colaborador = novaPessoa(PapelPessoa.COLABORADOR, entityManager.getReference(Setor.class, setorId));
                switch (property) {
                    case "cpf" -> colaborador.setCpf(" 22233344455 ");
                    case "matricula" -> colaborador.setMatricula(" cc-gerente ");
                    case "emailCorporativo" -> colaborador.setEmailCorporativo(" GERENTE.CC@EXEMPLO.INVALID ");
                    default -> throw new IllegalArgumentException("Campo de teste desconhecido");
                }
                return persistPessoa(entityManager, colaborador);
            });
            var committed = assertUniqueCommit(attempts, constraint);
            var expectedRole = committed.equals(attempts.getFirst()) ? PapelPessoa.GERENTE : PapelPessoa.COLABORADOR;
            inTransaction(entityManager -> {
                var stored = entityManager.createQuery("select p from Pessoa p where p.id in :ids", Pessoa.class)
                        .setParameter("ids", List.copyOf(pessoasCriadas)).getResultList();
                assertThat(stored).singleElement().satisfies(pessoa -> {
                    assertThat(pessoa.getId()).isEqualTo(committed.id());
                    assertThat(pessoa.getPapel()).isEqualTo(expectedRole);
                    assertThat(pessoa.getVersao()).isZero();
                    assertThat(pessoa.getVersaoIntegracao()).isEqualTo(1L);
                    switch (property) {
                        case "cpf" -> assertThat(pessoa.getCpf()).isEqualTo("22233344455");
                        case "matricula" -> assertThat(pessoa.getMatricula()).isEqualTo("CC-GERENTE");
                        case "emailCorporativo" -> assertThat(pessoa.getEmailCorporativo())
                                .isEqualTo("gerente.cc@exemplo.invalid");
                        default -> throw new IllegalArgumentException("Campo de teste desconhecido");
                    }
                });
                return null;
            });
        }

        private Pessoa novaPessoa(PapelPessoa papel, Setor setor) {
            boolean gerente = papel == PapelPessoa.GERENTE;
            return new Pessoa("Pessoa concorrente", gerente ? "222.333.444-55" : "44455566677",
                    gerente ? "gerente.cc@exemplo.invalid" : "colaborador.cc@exemplo.invalid",
                    gerente ? "CC-GERENTE" : "CC-COLABORADOR", "Analista", setor,
                    LocalDate.of(2026, 1, 15), null, SituacaoPessoa.ATIVO, papel);
        }

        private UUID persistPessoa(EntityManager entityManager, Pessoa pessoa) {
            entityManager.persist(pessoa);
            pessoasCriadas.add(pessoa.getId());
            return pessoa.getId();
        }

        private UUID persistSetor(EntityManager entityManager, String sigla) {
            var setor = new Setor("Setor concorrente", sigla, null, SituacaoSetor.ATIVO);
            entityManager.persist(setor);
            setoresCriados.add(setor.getId());
            return setor.getId();
        }

        private List<Attempt> race(Function<EntityManager, UUID> first, Function<EntityManager, UUID> second)
                throws Exception {
            var barrier = new CyclicBarrier(2);
            var executor = Executors.newFixedThreadPool(2);
            var futures = new ArrayList<Future<Attempt>>();
            try {
                futures.add(executor.submit(() -> attempt(first, barrier)));
                futures.add(executor.submit(() -> attempt(second, barrier)));
                return List.of(futures.get(0).get(30, TimeUnit.SECONDS), futures.get(1).get(30, TimeUnit.SECONDS));
            } finally {
                futures.forEach(future -> future.cancel(true));
                executor.shutdownNow();
                assertThat(executor.awaitTermination(10, TimeUnit.SECONDS))
                        .as("tarefas concorrentes encerradas antes da limpeza").isTrue();
            }
        }

        private Attempt attempt(Function<EntityManager, UUID> operation, CyclicBarrier barrier) throws Exception {
            try (var entityManager = entityManagerFactory.createEntityManager()) {
                var transaction = entityManager.getTransaction();
                UUID id = null;
                int backendPid = 0;
                try {
                    transaction.begin();
                    entityManager.createNativeQuery("SET LOCAL lock_timeout = '10s'").executeUpdate();
                    entityManager.createNativeQuery("SET LOCAL statement_timeout = '15s'").executeUpdate();
                    backendPid = ((Number) entityManager.createNativeQuery("SELECT pg_backend_pid()")
                            .getSingleResult()).intValue();
                    id = operation.apply(entityManager);
                    barrier.await(10, TimeUnit.SECONDS);
                    entityManager.flush();
                    transaction.commit();
                    return new Attempt(id, backendPid, null);
                } catch (PersistenceException failure) {
                    return new Attempt(id, backendPid, failure);
                } finally {
                    if (transaction.isActive()) {
                        transaction.rollback();
                    }
                }
            }
        }

        private Attempt assertSingleCommit(List<Attempt> attempts) {
            assertThat(attempts).hasSize(2).extracting(Attempt::backendPid).doesNotHaveDuplicates();
            assertThat(attempts).allSatisfy(attempt -> {
                assertThat(attempt.backendPid()).isPositive();
                assertThat(attempt.id()).isNotNull();
            });
            var committed = attempts.stream().filter(attempt -> attempt.failure() == null).toList();
            var rejected = attempts.stream().filter(attempt -> attempt.failure() != null).toList();
            assertThat(committed).hasSize(1);
            assertThat(rejected).hasSize(1);
            return committed.getFirst();
        }

        private Attempt assertUniqueCommit(List<Attempt> attempts, String constraint) {
            var committed = assertSingleCommit(attempts);
            Throwable cause = attempts.stream().filter(attempt -> attempt.failure() != null)
                    .findFirst().orElseThrow().failure();
            while (cause != null && !(cause instanceof ConstraintViolationException)) {
                cause = cause.getCause();
            }
            assertThat(cause).isInstanceOf(ConstraintViolationException.class);
            var violation = (ConstraintViolationException) cause;
            assertThat(violation.getConstraintName()).isEqualTo(constraint);
            assertThat(violation.getSQLException().getSQLState()).isEqualTo("23505");
            return committed;
        }

        private Flyway migrations(String schema, String target) {
            return Flyway.configure().dataSource(dataSource)
                    .locations("classpath:db/migration").schemas(schema).defaultSchema(schema)
                    .target(target).validateOnMigrate(true).cleanDisabled(true).baselineOnMigrate(false).load();
        }

        private List<String> appliedVersions(String schema) throws Exception {
            var versions = new ArrayList<String>();
            try (var connection = dataSource.getConnection();
                 var statement = connection.prepareStatement("SELECT version FROM " + schema
                         + ".flyway_schema_history WHERE success AND version IS NOT NULL ORDER BY installed_rank");
                 var result = statement.executeQuery()) {
                while (result.next()) {
                    versions.add(result.getString(1));
                }
            }
            return versions;
        }

        private record Attempt(UUID id, int backendPid, PersistenceException failure) {
        }
    }

    @Nested
    @Transactional
    class SetorRepositoryQueries {

        @Autowired
        private SetorRepository setorRepository;

        @Test
        void shouldFindExistingSiglasRegardlessOfSituacaoAndRejectMissingSigla() {
            setorRepository.saveAndFlush(new Setor("Setor ativo", " repo-at ", null, SituacaoSetor.ATIVO));
            setorRepository.saveAndFlush(new Setor("Setor inativo", " repo-in ", null, SituacaoSetor.INATIVO));

            assertThat(setorRepository.existsBySigla("REPO-AT")).isTrue();
            assertThat(setorRepository.existsBySigla("REPO-IN")).isTrue();
            assertThat(setorRepository.existsBySigla("REPO-AUSENTE")).isFalse();
        }

        @Test
        void shouldExcludeOnlyOwnIdentifierWhenCheckingSiglaUniqueness() {
            var first = setorRepository.saveAndFlush(
                    new Setor("Primeiro setor", "REPO-PRIMEIRO", null, SituacaoSetor.ATIVO));
            var second = setorRepository.saveAndFlush(
                    new Setor("Segundo setor", "REPO-SEGUNDO", null, SituacaoSetor.INATIVO));

            assertThat(setorRepository.existsBySiglaAndIdNot(first.getSigla(), first.getId())).isFalse();
            assertThat(setorRepository.existsBySiglaAndIdNot(first.getSigla(), second.getId())).isTrue();
            assertThat(setorRepository.existsBySiglaAndIdNot(second.getSigla(), second.getId())).isFalse();
            assertThat(setorRepository.existsBySiglaAndIdNot(second.getSigla(), first.getId())).isTrue();
        }

        @Test
        void shouldReturnFalseWhenNoSiglaMatchesEvenWithAnotherIdentifier() {
            var setor = setorRepository.saveAndFlush(
                    new Setor("Setor existente", "REPO-EXISTENTE", null, SituacaoSetor.ATIVO));

            assertThat(setorRepository.existsBySiglaAndIdNot("REPO-AUSENTE", setor.getId())).isFalse();
        }
    }

    @Nested
    class SetorRegistration {

        @Autowired
        private SetorService setorService;

        private final List<String> siglasUsadas = new ArrayList<>();

        @AfterEach
        void removeTestRecords() {
            if (!siglasUsadas.isEmpty()) {
                inTransaction(entityManager -> entityManager.createQuery("delete from Setor s where s.sigla in :siglas")
                        .setParameter("siglas", siglasUsadas).executeUpdate());
            }
        }

        @ParameterizedTest
        @EnumSource(SituacaoSetor.class)
        void shouldCommitRegistrationAndReturnGeneratedMetadata(SituacaoSetor situacao) {
            var beforeCreation = Instant.now();
            var response = cadastrar(new SetorCreateRequest(" Setor de serviço ",
                    " svc-" + situacao.name().toLowerCase(Locale.ROOT) + " ", " Descrição ", situacao));
            var afterCreation = Instant.now();

            assertThat(response.id()).isNotNull();
            assertThat(response.id().version()).isEqualTo(4);
            assertThat(response.versao()).isZero();
            assertThat(response.criadoEm()).isBetween(beforeCreation, afterCreation);
            assertThat(response.nome()).isEqualTo("Setor de serviço");
            assertThat(response.sigla()).isEqualTo("SVC-" + situacao.name());
            assertThat(response.descricao()).isEqualTo("Descrição");
            assertThat(response.situacao()).isEqualTo(situacao);

            inTransaction(entityManager -> {
                var stored = entityManager.find(Setor.class, response.id());
                assertThat(stored).isNotNull();
                assertThat(stored.getNome()).isEqualTo(response.nome());
                assertThat(stored.getSigla()).isEqualTo(response.sigla());
                assertThat(stored.getDescricao()).isEqualTo(response.descricao());
                assertThat(stored.getSituacao()).isEqualTo(response.situacao());
                assertThat(stored.getVersao()).isEqualTo(response.versao());
                // A precisão PostgreSQL é de microssegundos; o Instant Java pode ter nanos.
                assertThat(Duration.between(stored.getCriadoEm(), response.criadoEm()).abs())
                        .isLessThanOrEqualTo(Duration.ofNanos(1000));
                return null;
            });
        }

        @ParameterizedTest
        @EnumSource(SituacaoSetor.class)
        void shouldRejectExistingSiglaIncludingInactiveSetorWithoutAnotherInsert(SituacaoSetor situacao) {
            var sigla = "SVC-DUP-" + situacao.name();
            var original = cadastrar(new SetorCreateRequest("Original", sigla, null, situacao));

            assertThatThrownBy(() -> cadastrar(new SetorCreateRequest("Duplicado",
                    " " + sigla.toLowerCase(Locale.ROOT) + " ", null, SituacaoSetor.ATIVO)))
                    .isInstanceOf(SiglaDuplicadaException.class)
                    .hasMessage("Já existe um setor com a sigla informada.");

            inTransaction(entityManager -> {
                var stored = entityManager.createQuery("select s from Setor s where s.sigla = :sigla", Setor.class)
                        .setParameter("sigla", sigla).getResultList();
                assertThat(stored).singleElement().satisfies(setor -> {
                    assertThat(setor.getId()).isEqualTo(original.id());
                    assertThat(setor.getNome()).isEqualTo("Original");
                    assertThat(setor.getSituacao()).isEqualTo(situacao);
                    assertThat(setor.getVersao()).isEqualTo(original.versao());
                });
                return null;
            });
        }

        @Test
        void shouldRejectNullRequestThroughSpringProxyWithoutPersisting() {
            var countBefore = countSetores();

            assertThatThrownBy(() -> setorService.cadastrar(null))
                    .isInstanceOf(jakarta.validation.ConstraintViolationException.class);

            assertThat(countSetores()).isEqualTo(countBefore);
        }

        @Test
        void shouldCascadeRequestValidationThroughSpringProxyWithoutPersisting() {
            var countBefore = countSetores();

            assertThatThrownBy(() -> cadastrar(new SetorCreateRequest(" ", "SVC-INVALIDO", null, SituacaoSetor.ATIVO)))
                    .isInstanceOfSatisfying(jakarta.validation.ConstraintViolationException.class, failure ->
                            assertThat(failure.getConstraintViolations()).anySatisfy(violation ->
                                    assertThat(violation.getPropertyPath().toString()).endsWith(".nome")));

            assertThat(countSetores()).isEqualTo(countBefore);
        }

        @Test
        void shouldRollBackOtherDatabaseFailureAndAllowNewRegistration() {
            var sigla = "SVC-ROLLBACK";
            // PostgreSQL não armazena NUL em texto; provoca falha real sem alterar schema ou beans.
            var invalidName = "Setor" + (char) 0 + "inválido";
            assertThatThrownBy(() -> cadastrar(new SetorCreateRequest(invalidName, sigla, null, SituacaoSetor.ATIVO)))
                    .isInstanceOf(DataIntegrityViolationException.class);

            var countAfterFailure = inTransaction(entityManager -> entityManager.createQuery(
                    "select count(s) from Setor s where s.sigla = :sigla", Long.class)
                    .setParameter("sigla", sigla).getSingleResult());
            assertThat(countAfterFailure).isZero();

            var response = cadastrar(new SetorCreateRequest("Cadastro após rollback", sigla, null, SituacaoSetor.ATIVO));
            inTransaction(entityManager -> {
                var stored = entityManager.createQuery("select s from Setor s where s.sigla = :sigla", Setor.class)
                        .setParameter("sigla", sigla).getResultList();
                assertThat(stored).singleElement().satisfies(setor -> {
                    assertThat(setor.getId()).isEqualTo(response.id());
                    assertThat(setor.getNome()).isEqualTo("Cadastro após rollback");
                });
                return null;
            });
        }

        private SetorResponse cadastrar(SetorCreateRequest request) {
            siglasUsadas.add(request.sigla());
            return setorService.cadastrar(request);
        }

        private long countSetores() {
            return inTransaction(entityManager -> entityManager.createQuery("select count(s) from Setor s", Long.class)
                    .getSingleResult());
        }
    }

    @Nested
    class SetorQueries {

        @Autowired
        private SetorService setorService;

        private final List<Setor> setores = new ArrayList<>();

        @BeforeEach
        void seedQueryData() {
            inTransaction(entityManager -> {
                setores.add(new Setor("RF002 Alfa", "RF2-A", "Primeiro", SituacaoSetor.ATIVO));
                setores.add(new Setor("RF002 Beta", "RF2-B", null, SituacaoSetor.INATIVO));
                setores.add(new Setor("RF002 Alfa", "RF2-C", null, SituacaoSetor.INATIVO));
                setores.add(new Setor("RF002 Taxa 10%_!\\literal", "RF2-L", null, SituacaoSetor.ATIVO));
                setores.add(new Setor("RF002 Taxa 100XXliteral", "RF2-X", null, SituacaoSetor.INATIVO));
                setores.add(new Setor("RF002 Gama", "RF2-G", null, SituacaoSetor.ATIVO));
                setores.forEach(entityManager::persist);
                return null;
            });
        }

        @AfterEach
        void removeTestRecords() {
            var ids = setores.stream().map(Setor::getId).filter(java.util.Objects::nonNull).toList();
            if (!ids.isEmpty()) {
                inTransaction(entityManager -> entityManager.createQuery("delete from Setor s where s.id in :ids")
                        .setParameter("ids", ids).executeUpdate());
            }
        }

        @Test
        void shouldFindFullDetailByIdIncludingInactiveSetor() {
            var id = setores.get(1).getId();
            var stored = inTransaction(entityManager -> entityManager.find(Setor.class, id));

            assertThat(setorService.buscarPorId(id)).isEqualTo(new SetorResponse(id, stored.getNome(),
                    stored.getSigla(), stored.getDescricao(), stored.getSituacao(), stored.getCriadoEm(), stored.getVersao()));
            assertThatThrownBy(() -> setorService.buscarPorId(UUID.randomUUID()))
                    .isInstanceOf(SetorNaoEncontradoException.class);
        }

        @Test
        void shouldListBothSituacoesWithDefaultPageAndTreatBlankFiltersAsAbsent() {
            var result = setorService.listar(new SetorFiltro(" \t ", " \n ", null), SetorPaginacao.padrao());

            assertThat(result.items()).hasSize(6);
            assertThat(result.items()).extracting(item -> item.situacao())
                    .contains(SituacaoSetor.ATIVO, SituacaoSetor.INATIVO);
            assertThat(result.page()).isZero();
            assertThat(result.size()).isEqualTo(20);
            assertThat(result.totalElements()).isEqualTo(6);
            assertThat(result.totalPages()).isEqualTo(1);
        }

        @Test
        void shouldApplyEachFilterIncludingPartialCaseInsensitiveNameAndNormalizedSigla() {
            assertThat(setorService.listar(new SetorFiltro(" bEt ", null, null), SetorPaginacao.padrao()).items())
                    .extracting(item -> item.id()).containsExactly(setores.get(1).getId());
            assertThat(setorService.listar(new SetorFiltro(null, " rf2-b ", null), SetorPaginacao.padrao()).items())
                    .extracting(item -> item.id()).containsExactly(setores.get(1).getId());
            assertThat(setorService.listar(new SetorFiltro(null, null, SituacaoSetor.INATIVO), SetorPaginacao.padrao()).items())
                    .extracting(item -> item.id()).containsExactlyInAnyOrder(
                            setores.get(1).getId(), setores.get(2).getId(), setores.get(4).getId());
        }

        @Test
        void shouldCombinePresentFiltersByAnd() {
            var result = setorService.listar(new SetorFiltro(" aLfA ", " rf2-c ", SituacaoSetor.INATIVO),
                    SetorPaginacao.padrao());
            assertThat(result.items()).extracting(item -> item.id()).containsExactly(setores.get(2).getId());
            assertThat(setorService.listar(new SetorFiltro("Alfa", "RF2-C", SituacaoSetor.ATIVO),
                    SetorPaginacao.padrao()).items()).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {"%", "_", "!", "\\", "10%_!\\literal"})
        void shouldTreatLikeCharactersAndEscapeAsLiteralText(String text) {
            var result = setorService.listar(new SetorFiltro(text, null, null), SetorPaginacao.padrao());
            assertThat(result.items()).extracting(item -> item.id()).containsExactly(setores.get(3).getId());
            assertThat(result.totalElements()).isEqualTo(1);
        }

        @Test
        void shouldPaginateWithMultipleSortsInRequestedPriority() {
            var pageable = PageRequest.of(1, 2, Sort.by(Sort.Order.desc("situacao"), Sort.Order.desc("sigla")));

            var result = setorService.listar(new SetorFiltro(null, null, null), pageable);

            assertThat(result.items()).extracting(item -> item.id())
                    .containsExactly(setores.get(1).getId(), setores.get(3).getId());
            assertThat(result.page()).isEqualTo(1);
            assertThat(result.size()).isEqualTo(2);
            assertThat(result.totalElements()).isEqualTo(6);
            assertThat(result.totalPages()).isEqualTo(3);
        }

        @Test
        void shouldBreakEqualNamesByIdDeterministicallyAcrossPages() {
            // UUID PostgreSQL usa ordem de bytes sem sinal; texto canônico preserva essa ordem.
            var expected = List.of(setores.get(0).getId(), setores.get(2).getId()).stream()
                    .sorted(Comparator.comparing(UUID::toString)).toList();
            var filtro = new SetorFiltro("RF002 Alfa", null, null);

            var first = setorService.listar(filtro, PageRequest.of(0, 1));
            var second = setorService.listar(filtro, PageRequest.of(1, 1));

            assertThat(first.items()).extracting(item -> item.id()).containsExactly(expected.get(0));
            assertThat(second.items()).extracting(item -> item.id()).containsExactly(expected.get(1));
            assertThat(first.totalElements()).isEqualTo(2);
            assertThat(second.totalPages()).isEqualTo(2);
        }

        @Test
        void shouldOrderByCreationAndExplicitDescendingId() {
            var ids = setores.stream().map(Setor::getId).toList();
            // Releitura evita comparar nanos da fixture com os microssegundos persistidos.
            var expected = inTransaction(entityManager -> entityManager
                    .createQuery("select s from Setor s where s.id in :ids", Setor.class)
                    .setParameter("ids", ids).getResultList()).stream()
                    .sorted(Comparator.comparing(Setor::getCriadoEm).reversed()
                            .thenComparing(setor -> setor.getId().toString(), Comparator.reverseOrder()))
                    .map(Setor::getId).toList();
            var pageable = PageRequest.of(0, 20, Sort.by(Sort.Order.desc("criadoEm"), Sort.Order.desc("id")));

            var result = setorService.listar(new SetorFiltro(null, null, null), pageable);

            assertThat(result.items()).extracting(item -> item.id()).containsExactlyElementsOf(expected);
        }

        @Test
        void shouldKeepCorrectMetadataForNoMatchesAndPageBeyondLast() {
            var noMatches = setorService.listar(new SetorFiltro("RF002 Ausente", null, null), SetorPaginacao.padrao());
            assertThat(noMatches.items()).isEmpty();
            assertThat(noMatches.page()).isZero();
            assertThat(noMatches.size()).isEqualTo(20);
            assertThat(noMatches.totalElements()).isZero();
            assertThat(noMatches.totalPages()).isZero();

            var beyond = setorService.listar(new SetorFiltro(null, null, null), PageRequest.of(10, 2));
            assertThat(beyond.items()).isEmpty();
            assertThat(beyond.page()).isEqualTo(10);
            assertThat(beyond.size()).isEqualTo(2);
            assertThat(beyond.totalElements()).isEqualTo(6);
            assertThat(beyond.totalPages()).isEqualTo(3);
        }

        @Test
        void shouldRejectInvalidPageSortAndParametersThroughSpringProxy() {
            var filtro = new SetorFiltro(null, null, null);
            assertThatThrownBy(() -> setorService.listar(filtro, Pageable.unpaged()))
                    .isInstanceOf(ConsultaSetorInvalidaException.class);
            assertThatThrownBy(() -> setorService.listar(filtro, PageRequest.of(0, 101)))
                    .isInstanceOf(ConsultaSetorInvalidaException.class);
            assertThatThrownBy(() -> setorService.listar(filtro, PageRequest.of(Integer.MAX_VALUE, 20)))
                    .isInstanceOf(ConsultaSetorInvalidaException.class);
            assertThatThrownBy(() -> setorService.listar(filtro, PageRequest.of(0, 20, Sort.by("descricao"))))
                    .isInstanceOf(ConsultaSetorInvalidaException.class);
            assertThatThrownBy(() -> setorService.buscarPorId(null))
                    .isInstanceOf(jakarta.validation.ConstraintViolationException.class);
            assertThatThrownBy(() -> setorService.listar(null, SetorPaginacao.padrao()))
                    .isInstanceOf(jakarta.validation.ConstraintViolationException.class);
            assertThatThrownBy(() -> setorService.listar(filtro, null))
                    .isInstanceOf(jakarta.validation.ConstraintViolationException.class);
            assertThatThrownBy(() -> setorService.listar(new SetorFiltro("N".repeat(151), "A".repeat(151), null),
                    SetorPaginacao.padrao())).isInstanceOf(jakarta.validation.ConstraintViolationException.class);
        }
    }

    @Nested
    class SetorUpdates {
        @Autowired private SetorService service;
        private final List<UUID> ids = new ArrayList<>();

        @AfterEach
        void cleanup() {
            inTransaction(em -> {
                ids.forEach(id -> em.remove(em.find(Setor.class, id)));
                return null;
            });
        }

        @ParameterizedTest
        @EnumSource(SituacaoSetor.class)
        void shouldUpdateManagedSectorAndReturnCommittedVersion(SituacaoSetor situacao) {
            var before = seed(situacao);
            var response = service.atualizar(before.id(), before.versao(),
                    new SetorUpdateRequest(" Novo nome ", " upd_novo ", null));
            assertThat(response.id()).isEqualTo(before.id());
            assertThat(response.criadoEm()).isEqualTo(before.criadoEm());
            assertThat(response.situacao()).isEqualTo(situacao);
            assertThat(response.versao()).isEqualTo(before.versao() + 1);
            assertThat(response.nome()).isEqualTo("Novo nome");
            assertThat(response.sigla()).isEqualTo("UPD_NOVO");
            assertThat(response.descricao()).isNull();
            assertThat(service.buscarPorId(before.id())).isEqualTo(response);
        }

        @Test
        void shouldKeepVersionWhenNormalizedValuesHaveNotChangedButStillRejectStaleVersion() {
            var before = seed(SituacaoSetor.ATIVO);
            var request = new SetorUpdateRequest(" Original ", " upd_base ", " Descrição ");
            assertThat(service.atualizar(before.id(), before.versao(), request)).isEqualTo(before);
            assertThatThrownBy(() -> service.atualizar(before.id(), before.versao() + 1, request))
                    .isInstanceOf(VersaoDesatualizadaException.class);
            assertThat(service.buscarPorId(before.id())).isEqualTo(before);
        }

        @Test
        void shouldRejectDuplicateIncludingInactiveAndLeaveBothRowsUnchanged() {
            var before = seed(SituacaoSetor.ATIVO);
            var createdOther = service.cadastrar(new SetorCreateRequest("Outro", "UPD_OTHER", null, SituacaoSetor.INATIVO));
            ids.add(createdOther.id());
            var other = service.buscarPorId(createdOther.id());
            assertThatThrownBy(() -> service.atualizar(before.id(), before.versao(),
                    new SetorUpdateRequest("Alterado", other.sigla(), null)))
                    .isInstanceOf(SiglaDuplicadaException.class);
            assertThat(service.buscarPorId(before.id())).isEqualTo(before);
            assertThat(service.buscarPorId(other.id())).isEqualTo(other);
        }

        @Test
        void shouldRejectMissingAndInvalidParametersThroughSpringProxy() {
            var request = new SetorUpdateRequest("Nome", "UPD_VALID", null);
            assertThatThrownBy(() -> service.atualizar(UUID.randomUUID(), 0L, request))
                    .isInstanceOf(SetorNaoEncontradoException.class);
            assertInvalid(() -> service.atualizar(null, 0L, request));
            assertInvalid(() -> service.atualizar(UUID.randomUUID(), null, request));
            assertInvalid(() -> service.atualizar(UUID.randomUUID(), -1L, request));
            assertInvalid(() -> service.atualizar(UUID.randomUUID(), 0L, null));
            assertInvalid(() -> service.atualizar(UUID.randomUUID(), 0L, new SetorUpdateRequest(" ", "?", null)));
        }

        @Test
        void shouldRollbackDirtyChangesAfterRealDatabaseFailure() {
            var before = seed(SituacaoSetor.ATIVO);
            assertThatThrownBy(() -> service.atualizar(before.id(), before.versao(),
                    new SetorUpdateRequest("Nome" + (char) 0 + "Invalido", "UPD_FAILED", null)))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThat(service.buscarPorId(before.id())).isEqualTo(before);
            var after = service.atualizar(before.id(), before.versao(),
                    new SetorUpdateRequest("Recuperado", before.sigla(), null));
            assertThat(after.versao()).isEqualTo(before.versao() + 1);
        }

        private SetorResponse seed(SituacaoSetor situacao) {
            var created = service.cadastrar(new SetorCreateRequest("Original", "UPD_BASE", "Descrição", situacao));
            ids.add(created.id());
            // Releitura independente considera a precisão temporal persistida pelo PostgreSQL.
            return service.buscarPorId(created.id());
        }

        private void assertInvalid(org.assertj.core.api.ThrowableAssert.ThrowingCallable operation) {
            assertThatThrownBy(operation).isInstanceOf(jakarta.validation.ConstraintViolationException.class);
        }
    }

    @Nested
    class SetorStatusChanges {
        @Autowired private SetorService service;
        private final List<UUID> setorIds = new ArrayList<>();
        private final List<UUID> pessoaIds = new ArrayList<>();

        @AfterEach
        void cleanup() {
            inTransaction(em -> {
                pessoaIds.forEach(id -> em.remove(em.find(Pessoa.class, id)));
                em.flush();
                setorIds.forEach(id -> em.remove(em.find(Setor.class, id)));
                return null;
            });
        }

        @Test
        void shouldInactivateAndReactivatePreservingExistingAssociationAndOtherAttributes() {
            var before = seed();
            var pessoaId = inTransaction(em -> {
                var pessoa = new Pessoa("Pessoa situação", "12345678909", "status@exemplo.invalid",
                        "STATUS_001", "Analista", em.getReference(Setor.class, before.id()),
                        LocalDate.of(2026, 1, 15), null, SituacaoPessoa.ATIVO, PapelPessoa.COLABORADOR);
                em.persist(pessoa);
                return pessoa.getId();
            });
            pessoaIds.add(pessoaId);
            var inactive = service.alterarSituacao(before.id(), before.versao(), new SituacaoRequest(SituacaoSetor.INATIVO));
            assertThat(inactive.situacao()).isEqualTo(SituacaoSetor.INATIVO);
            assertThat(inactive.versao()).isEqualTo(before.versao() + 1);
            assertThat(inactive).usingRecursiveComparison().ignoringFields("situacao", "versao").isEqualTo(before);
            assertThat(service.buscarPorId(before.id())).isEqualTo(inactive);
            UUID linkedSetor = inTransaction(em -> em.find(Pessoa.class, pessoaId).getSetor().getId());
            assertThat(linkedSetor).isEqualTo(before.id());
            var active = service.alterarSituacao(before.id(), inactive.versao(), new SituacaoRequest(SituacaoSetor.ATIVO));
            assertThat(active.situacao()).isEqualTo(SituacaoSetor.ATIVO);
            assertThat(active.versao()).isEqualTo(before.versao() + 2);
            assertThat(active).usingRecursiveComparison().ignoringFields("versao").isEqualTo(before);
            assertThat(service.buscarPorId(before.id())).isEqualTo(active);
            UUID linkedAfterReactivation = inTransaction(em -> em.find(Pessoa.class, pessoaId).getSetor().getId());
            assertThat(linkedAfterReactivation).isEqualTo(before.id());
        }

        @ParameterizedTest
        @EnumSource(SituacaoSetor.class)
        void shouldReturnUnchangedStateWithoutIncrementAndRejectStaleVersion(SituacaoSetor status) {
            var before = seed();
            if (status != before.situacao()) {
                before = service.alterarSituacao(before.id(), before.versao(), new SituacaoRequest(status));
            }
            var current = before;
            var request = new SituacaoRequest(status);
            assertThat(service.alterarSituacao(current.id(), current.versao(), request)).isEqualTo(current);
            assertThatThrownBy(() -> service.alterarSituacao(current.id(), current.versao() + 1, request))
                    .isInstanceOf(VersaoDesatualizadaException.class);
            assertThat(service.buscarPorId(current.id())).isEqualTo(current);
        }

        @Test
        void shouldRejectInvalidParametersAndLeavePersistedStatusUnchanged() {
            var before = seed();
            var request = new SituacaoRequest(SituacaoSetor.INATIVO);
            assertInvalid(() -> service.alterarSituacao(null, 0L, request));
            assertInvalid(() -> service.alterarSituacao(before.id(), null, request));
            assertInvalid(() -> service.alterarSituacao(before.id(), -1L, request));
            assertInvalid(() -> service.alterarSituacao(before.id(), before.versao(), null));
            assertInvalid(() -> service.alterarSituacao(before.id(), before.versao(), new SituacaoRequest(null)));
            assertThatThrownBy(() -> service.alterarSituacao(UUID.randomUUID(), 0L, request))
                    .isInstanceOf(SetorNaoEncontradoException.class);
            assertThat(service.buscarPorId(before.id())).isEqualTo(before);
        }

        @Test
        void shouldRejectStaleMutationWithoutChangingStatusOrVersion() {
            var before = seed();
            assertThatThrownBy(() -> service.alterarSituacao(before.id(), before.versao() + 1,
                    new SituacaoRequest(SituacaoSetor.INATIVO)))
                    .isInstanceOf(VersaoDesatualizadaException.class);
            assertThat(service.buscarPorId(before.id())).isEqualTo(before);
        }

        private SetorResponse seed() {
            var created = service.cadastrar(new SetorCreateRequest("Situação", "ST_INTEGRATION", "Preservar", SituacaoSetor.ATIVO));
            setorIds.add(created.id());
            return service.buscarPorId(created.id());
        }

        private void assertInvalid(org.assertj.core.api.ThrowableAssert.ThrowingCallable operation) {
            assertThatThrownBy(operation).isInstanceOf(jakarta.validation.ConstraintViolationException.class);
        }
    }

    @Nested
    class SetorServiceConcurrency {
        @Autowired private SetorService service;
        @Autowired private SetorRepository repository;
        private final ConcurrentLinkedQueue<UUID> setorIds = new ConcurrentLinkedQueue<>();
        private final ConcurrentLinkedQueue<UUID> pessoaIds = new ConcurrentLinkedQueue<>();

        @AfterEach
        void cleanup() {
            inTransaction(em -> {
                pessoaIds.forEach(id -> {
                    var pessoa = em.find(Pessoa.class, id);
                    if (pessoa != null) {
                        em.remove(pessoa);
                    }
                });
                em.flush();
                setorIds.forEach(id -> {
                    var setor = em.find(Setor.class, id);
                    if (setor != null) {
                        em.remove(setor);
                    }
                });
                return null;
            });
        }

        @Test
        void shouldArbitrateConcurrentRegistrationsThroughRealUniqueConstraint() throws Exception {
            var attempts = contend(em -> register(" race_create ").id(), em -> register("RACE_CREATE").id());
            assertThat(attempts.getFirst().failure()).isNull();
            assertUniqueViolation(attempts.getLast());
            Long count = inTransaction(em -> em.createQuery(
                    "select count(s) from Setor s where s.sigla = :sigla", Long.class)
                    .setParameter("sigla", "RACE_CREATE").getSingleResult());
            assertThat(count).isEqualTo(1);
            assertThat(service.buscarPorId(attempts.getFirst().id()).sigla()).isEqualTo("RACE_CREATE");
        }

        @Test
        void shouldRejectConcurrentUpdatesOfDifferentSectorsToSameSiglaAndRollbackLoser() throws Exception {
            var first = seed("RACE_FIRST");
            var second = seed("RACE_SECOND");
            var request = new SetorUpdateRequest("Nome disputado", "RACE_TARGET", null);
            var attempts = contend(em -> service.atualizar(first.id(), first.versao(), request).id(),
                    em -> service.atualizar(second.id(), second.versao(), request).id());
            assertThat(attempts.getFirst().failure()).isNull();
            assertUniqueViolation(attempts.getLast());
            var persisted = service.buscarPorId(first.id());
            assertThat(persisted.sigla()).isEqualTo("RACE_TARGET");
            assertThat(persisted.versao()).isEqualTo(first.versao() + 1);
            assertThat(service.buscarPorId(second.id())).isEqualTo(second);
            Long count = inTransaction(em -> em.createQuery(
                    "select count(s) from Setor s where s.sigla = :sigla", Long.class)
                    .setParameter("sigla", "RACE_TARGET").getSingleResult());
            assertThat(count).isEqualTo(1);
        }

        @Test
        void shouldSerializeTwoUpdatesAndRejectSameExpectedVersionAfterWaiting() throws Exception {
            var before = seed("RACE_VERSION");
            var attempts = contend(em -> service.atualizar(before.id(), before.versao(),
                            new SetorUpdateRequest("Primeiro", before.sigla(), null)).id(),
                    em -> service.atualizar(before.id(), before.versao(),
                            new SetorUpdateRequest("Segundo", before.sigla(), "Perdedor")).id());
            assertThat(attempts.getFirst().failure()).isNull();
            assertThat(attempts.getLast().failure()).isInstanceOf(VersaoDesatualizadaException.class);
            var persisted = service.buscarPorId(before.id());
            assertThat(persisted.nome()).isEqualTo("Primeiro");
            assertThat(persisted.descricao()).isNull();
            assertThat(persisted.versao()).isEqualTo(before.versao() + 1);
            assertThat(persisted.situacao()).isEqualTo(SituacaoSetor.ATIVO);
        }

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void shouldSerializeUpdateAndStatusChangeUsingSameRowLock(boolean updateFirst) throws Exception {
            var before = seed("RACE_STATUS");
            Function<EntityManager, UUID> update = em -> service.atualizar(before.id(), before.versao(),
                    new SetorUpdateRequest("Atualizado", before.sigla(), null)).id();
            Function<EntityManager, UUID> inactivate = em -> service.alterarSituacao(before.id(), before.versao(),
                    new SituacaoRequest(SituacaoSetor.INATIVO)).id();
            var attempts = contend(updateFirst ? update : inactivate, updateFirst ? inactivate : update);
            assertThat(attempts.getFirst().failure()).isNull();
            assertThat(attempts.getLast().failure()).isInstanceOf(VersaoDesatualizadaException.class);
            var persisted = service.buscarPorId(before.id());
            assertThat(persisted.versao()).isEqualTo(before.versao() + 1);
            assertThat(persisted.nome()).isEqualTo(updateFirst ? "Atualizado" : before.nome());
            assertThat(persisted.situacao()).isEqualTo(updateFirst ? SituacaoSetor.ATIVO : SituacaoSetor.INATIVO);
            assertThat(persisted.criadoEm()).isEqualTo(before.criadoEm());
        }

        @Test
        void shouldPreserveAssociationCommittedBeforeInactivationUnderDestinationLockProtocol() throws Exception {
            var before = seed("PROTO_BEFORE");
            var attempts = contend(em -> associateFollowingFutureProtocol(em, before.id()),
                    em -> service.alterarSituacao(before.id(), before.versao(),
                            new SituacaoRequest(SituacaoSetor.INATIVO)).id());
            assertThat(attempts).allSatisfy(attempt -> assertThat(attempt.failure()).isNull());
            UUID linkedSetor = inTransaction(em -> em.find(Pessoa.class, attempts.getFirst().id()).getSetor().getId());
            assertThat(linkedSetor).isEqualTo(before.id());
            var persisted = service.buscarPorId(before.id());
            assertThat(persisted.situacao()).isEqualTo(SituacaoSetor.INATIVO);
            assertThat(persisted.versao()).isEqualTo(before.versao() + 1);
        }

        @Test
        void shouldRejectAssociationAttemptAfterInactivationUnderDestinationLockProtocol() throws Exception {
            var before = seed("PROTO_AFTER");
            var attempts = contend(em -> service.alterarSituacao(before.id(), before.versao(),
                            new SituacaoRequest(SituacaoSetor.INATIVO)).id(),
                    em -> associateFollowingFutureProtocol(em, before.id()));
            assertThat(attempts.getFirst().failure()).isNull();
            assertThat(attempts.getLast().failure()).isInstanceOf(IllegalStateException.class)
                    .hasMessage("Setor inativo no protocolo de teste.");
            Long associations = inTransaction(em -> em.createQuery(
                    "select count(p) from Pessoa p where p.setor.id = :id", Long.class)
                    .setParameter("id", before.id()).getSingleResult());
            assertThat(associations).isZero();
            assertThat(service.buscarPorId(before.id()).situacao()).isEqualTo(SituacaoSetor.INATIVO);
        }

        @Test
        void shouldRollbackFlushedStatusWhenParticipatingTransactionFails() {
            var before = seed("RACE_ROLLBACK");
            var transaction = new TransactionTemplate(transactionManager);
            assertThatThrownBy(() -> transaction.execute(status -> {
                service.alterarSituacao(before.id(), before.versao(), new SituacaoRequest(SituacaoSetor.INATIVO));
                throw new IllegalStateException("Falha sintética após flush.");
            })).isInstanceOf(IllegalStateException.class).hasMessage("Falha sintética após flush.");
            assertThat(service.buscarPorId(before.id())).isEqualTo(before);
        }

        // Simulação exclusiva de teste: comprova o protocolo, não implementa PessoaService.
        private UUID associateFollowingFutureProtocol(EntityManager em, UUID setorId) {
            var setor = repository.findByIdForUpdate(setorId).orElseThrow();
            if (setor.getSituacao() != SituacaoSetor.ATIVO) {
                throw new IllegalStateException("Setor inativo no protocolo de teste.");
            }
            var pessoa = new Pessoa("Pessoa protocolo", "55566677788", "protocolo@exemplo.invalid",
                    "PROTO_LOCK", "Analista", setor, LocalDate.of(2026, 1, 15), null,
                    SituacaoPessoa.ATIVO, PapelPessoa.COLABORADOR);
            em.persist(pessoa);
            pessoaIds.add(pessoa.getId());
            em.flush();
            return pessoa.getId();
        }

        private SetorResponse register(String sigla) {
            var created = service.cadastrar(new SetorCreateRequest("Concorrência", sigla, "Original", SituacaoSetor.ATIVO));
            setorIds.add(created.id());
            return created;
        }

        private SetorResponse seed(String sigla) {
            return service.buscarPorId(register(sigla).id());
        }

        private void assertUniqueViolation(ServiceAttempt attempt) {
            assertThat(attempt.failure()).isInstanceOf(SiglaDuplicadaException.class);
            for (Throwable cause = attempt.failure(); cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation) {
                    assertThat(violation.getConstraintName()).isEqualTo("uk_setores_sigla");
                    assertThat(violation.getSQLState()).isEqualTo("23505");
                    return;
                }
            }
            throw new AssertionError("A rejeição não contém a constraint PostgreSQL esperada.");
        }
    }

    @Nested
    class PessoaRepositoryQueries {
        @Autowired private br.com.portalcolaborador.colaborador.pessoa.repository.PessoaRepository repository;
        private UUID id;
        @AfterEach
        void cleanup() {
            if (id != null) { inTransaction(em -> { em.remove(em.find(Pessoa.class, id)); return null; }); }
        }
        @Test
        void shouldFindGlobalUniqueKeysAndSegregateRoleInDerivedQuery() {
            id = inTransaction(em -> {
                var pessoa = new Pessoa("Repository", "52998224725", "repo@empresa.example.com", "PR_001", "Cargo", null,
                        LocalDate.of(2026, 1, 15), null, SituacaoPessoa.INATIVO, PapelPessoa.GERENTE);
                em.persist(pessoa);
                return pessoa.getId();
            });
            assertThat(repository.existsByCpf("52998224725")).isTrue();
            assertThat(repository.existsByCpf("11122233344")).isFalse();
            assertThat(repository.existsByMatricula("PR_001")).isTrue();
            assertThat(repository.existsByMatricula("PR_MISSING")).isFalse();
            assertThat(repository.existsByEmailCorporativo("repo@empresa.example.com")).isTrue();
            assertThat(repository.existsByEmailCorporativo("missing@empresa.example.com")).isFalse();
            assertThat(repository.findByIdAndPapel(id, PapelPessoa.GERENTE)).isPresent();
            assertThat(repository.findByIdAndPapel(id, PapelPessoa.COLABORADOR)).isEmpty();
            assertThat(repository.findByIdAndPapel(UUID.randomUUID(), PapelPessoa.GERENTE)).isEmpty();
        }
    }

    @Nested
    class PessoaDomain {
        @Autowired private PessoaService pessoas;
        @Autowired private PessoaRepository pessoaRepository;
        @Autowired private SetorService setores;
        private final List<UUID> pessoasCriadas = new ArrayList<>();
        private final List<UUID> setoresCriados = new ArrayList<>();
        private final LocalDate admissao = LocalDate.of(2027, 1, 15);

        @AfterEach
        void cleanup() {
            inTransaction(em -> {
                pessoasCriadas.forEach(id -> em.remove(em.find(Pessoa.class, id)));
                em.flush();
                setoresCriados.forEach(id -> em.remove(em.find(Setor.class, id)));
                return null;
            });
        }

        @ParameterizedTest
        @EnumSource(SituacaoPessoa.class)
        void shouldRegisterBothRolesAndReturnAssignedMetadata(SituacaoPessoa situacao) {
            var setor = novoSetor(SituacaoSetor.ATIVO);
            var gerente = pessoas.cadastrarGerente(new GerenteCreateRequest(" Gerente ", "529.982.247-25",
                    " G@EMPRESA.EXAMPLE.COM ", " 0001-g ", " Cargo ", null, admissao, "11987654321", situacao));
            pessoasCriadas.add(gerente.id());
            var colaborador = pessoas.cadastrarColaborador(new ColaboradorCreateRequest("Colaborador", "11144477735",
                    "c@empresa.example.com", "0002-C", "Cargo", setor.id(), admissao, null, situacao));
            pessoasCriadas.add(colaborador.id());
            assertThat(gerente.papel()).isEqualTo(PapelPessoa.GERENTE);
            assertThat(gerente.setorId()).isNull();
            assertThat(gerente.cpf()).isEqualTo("52998224725");
            assertThat(gerente.telefone()).isEqualTo("+5511987654321");
            assertThat(colaborador.papel()).isEqualTo(PapelPessoa.COLABORADOR);
            assertThat(colaborador.setorId()).isEqualTo(setor.id());
            for (var response : List.of(gerente, colaborador)) {
                assertThat(response.id()).isNotNull();
                assertThat(response.criadoEm()).isNotNull();
                assertThat(response.versao()).isZero();
                assertThat(response.situacao()).isEqualTo(situacao);
                Long integracao = inTransaction(em -> em.find(Pessoa.class, response.id()).getVersaoIntegracao());
                assertThat(integracao).isEqualTo(1L);
            }
        }

        @ParameterizedTest
        @ValueSource(ints = {0, 1, 2})
        void shouldRejectGlobalDuplicateAcrossRolesWithoutPersistingLoser(int key) {
            var setor = novoSetor(SituacaoSetor.ATIVO);
            gerente("52998224725", "original@empresa.example.com", "ORIGINAL", null);
            var request = new ColaboradorCreateRequest("Duplicado", key == 0 ? "52998224725" : "11144477735",
                    key == 2 ? "original@empresa.example.com" : "outro@empresa.example.com",
                    key == 1 ? "ORIGINAL" : "OUTRO", "Cargo", setor.id(), admissao, null, SituacaoPessoa.ATIVO);
            assertThatThrownBy(() -> pessoas.cadastrarColaborador(request))
                    .isInstanceOf(DadosPessoaDuplicadosException.class)
                    .satisfies(error -> assertThat(((DadosPessoaDuplicadosException) error).getCodigo())
                            .isEqualTo(List.of("CPF_DUPLICADO", "MATRICULA_DUPLICADA", "EMAIL_DUPLICADO").get(key)));
            assertThat(pessoaRepository.existsByMatricula("OUTRO")).isFalse();
            assertThat(pessoasCriadas).hasSize(1);
        }

        @Test
        void shouldValidateDomainAssociationAndProxyParameters() {
            var inactive = novoSetor(SituacaoSetor.INATIVO);
            var valid = new GerenteCreateRequest("Pessoa", "52998224725", "a@empresa.example.com", "P_BAD", "Cargo",
                    null, admissao, null, SituacaoPessoa.ATIVO);
            assertThatThrownBy(() -> pessoas.cadastrarGerente(new GerenteCreateRequest(valid.nome(), valid.cpf(),
                    "a@outra.example.com", valid.matricula(), valid.cargo(), null, admissao, null, valid.situacao())))
                    .isInstanceOf(DominioCorporativoInvalidoException.class);
            for (var id : List.of(inactive.id(), UUID.randomUUID())) {
                assertThatThrownBy(() -> pessoas.cadastrarGerente(new GerenteCreateRequest(valid.nome(), valid.cpf(),
                        valid.emailCorporativo(), valid.matricula(), valid.cargo(), id, admissao, null, valid.situacao())))
                        .isInstanceOf(id.equals(inactive.id()) ? SetorInativoException.class : SetorNaoEncontradoException.class);
            }
            assertThatThrownBy(() -> pessoas.cadastrarColaborador(new ColaboradorCreateRequest(valid.nome(), valid.cpf(),
                    valid.emailCorporativo(), valid.matricula(), valid.cargo(), null, admissao, null, valid.situacao())))
                    .isInstanceOf(jakarta.validation.ConstraintViolationException.class);
            assertThatThrownBy(() -> pessoas.cadastrarGerente(null)).isInstanceOf(jakarta.validation.ConstraintViolationException.class);
            assertThat(pessoaRepository.existsByMatricula("P_BAD")).isFalse();
            var linked = gerente(valid.cpf(), valid.emailCorporativo(), valid.matricula(), novoSetor(SituacaoSetor.ATIVO).id());
            assertThat(linked.setorId()).isNotNull();
        }

        @Test
        void shouldRollbackRegistrationAfterRealDatabaseRejectionAndAllowNextTransaction() {
            assertThatThrownBy(() -> pessoas.cadastrarGerente(new GerenteCreateRequest("Nome" + (char) 0 + "Inválido",
                    "52998224725", "fail@empresa.example.com", "P_FAIL", "Cargo", null, admissao, null, SituacaoPessoa.ATIVO)))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThat(pessoaRepository.existsByMatricula("P_FAIL")).isFalse();
            assertThat(gerente("52998224725", "fail@empresa.example.com", "P_FAIL", null).id()).isNotNull();
        }

        @Test
        void shouldSegregateDetailsAndPaginatedQueriesByRoleIncludingInactivePeople() {
            var setor = novoSetor(SituacaoSetor.ATIVO);
            var gerente = gerente("52998224725", "g@empresa.example.com", "QUERY_G", setor.id());
            var colaborador = pessoas.cadastrarColaborador(new ColaboradorCreateRequest("Nome literal %_!", "11144477735",
                    "c@empresa.example.com", "QUERY_C", "Cargo", setor.id(), admissao, null, SituacaoPessoa.INATIVO));
            pessoasCriadas.add(colaborador.id());
            assertThat(pessoas.buscarGerentePorId(gerente.id()).id()).isEqualTo(gerente.id());
            assertThat(pessoas.buscarColaboradorPorId(colaborador.id()).id()).isEqualTo(colaborador.id());
            assertThatThrownBy(() -> pessoas.buscarGerentePorId(colaborador.id())).isInstanceOf(PessoaNaoEncontradaException.class);
            assertThatThrownBy(() -> pessoas.buscarColaboradorPorId(gerente.id())).isInstanceOf(PessoaNaoEncontradaException.class);
            assertThatThrownBy(() -> pessoas.buscarGerentePorId(UUID.randomUUID())).isInstanceOf(PessoaNaoEncontradaException.class);
            var all = pessoas.listarColaboradores(new PessoaFiltro(null, null, null), PageRequest.of(0, 20));
            assertThat(all.items()).extracting(PessoaResumoResponse::id).containsExactly(colaborador.id());
            assertThat(all.items().getFirst().situacao()).isEqualTo(SituacaoPessoa.INATIVO);
            for (var filtro : List.of(new PessoaFiltro(" LITERAL ", null, null),
                    new PessoaFiltro("%_!", null, null), new PessoaFiltro(null, SituacaoPessoa.INATIVO, null),
                    new PessoaFiltro(null, null, setor.id()), new PessoaFiltro("LITERAL", SituacaoPessoa.INATIVO, setor.id()))) {
                assertThat(pessoas.listarColaboradores(filtro, PageRequest.of(0, 20)).items())
                        .extracting(PessoaResumoResponse::id).containsExactly(colaborador.id());
            }
            assertThat(pessoas.listarColaboradores(new PessoaFiltro("LITERAL", SituacaoPessoa.ATIVO, setor.id()),
                    PageRequest.of(0, 20)).items()).isEmpty();
            assertThat(pessoas.listarColaboradores(new PessoaFiltro(null, null, UUID.randomUUID()),
                    PageRequest.of(0, 20)).totalElements()).isZero();
        }

        @Test
        void shouldReturnDeterministicPagesMetadataAndAvoidLoadingSectorEntities() {
            var setor = novoSetor(SituacaoSetor.ATIVO);
            var first = gerente("52998224725", "p1@empresa.example.com", "QUERY_A", setor.id());
            var second = gerente("11144477735", "p2@empresa.example.com", "QUERY_B", setor.id());
            var filter = new PessoaFiltro("Gerente", null, null);
            var orderedIds = java.util.stream.Stream.of(first.id(), second.id()).sorted(Comparator.comparing(UUID::toString)).toList();
            var page0 = pessoas.listarGerentes(filter, PageRequest.of(0, 1));
            var page1 = pessoas.listarGerentes(filter, PageRequest.of(1, 1));
            assertThat(page0.items().getFirst().id()).isEqualTo(orderedIds.getFirst());
            assertThat(page1.items().getFirst().id()).isEqualTo(orderedIds.getLast());
            assertThat(page0.page()).isZero();
            assertThat(page0.size()).isEqualTo(1);
            assertThat(page0.totalElements()).isEqualTo(2);
            assertThat(page0.totalPages()).isEqualTo(2);
            var empty = pessoas.listarGerentes(filter, PageRequest.of(4, 1));
            assertThat(empty.items()).isEmpty();
            assertThat(empty.totalElements()).isEqualTo(2);
            assertThat(empty.totalPages()).isEqualTo(2);
            var sorted = pessoas.listarGerentes(filter, PageRequest.of(0, 20,
                    Sort.by(Sort.Order.desc("matricula"), Sort.Order.asc("cargo"))));
            assertThat(sorted.items()).extracting(PessoaResumoResponse::id).containsExactly(second.id(), first.id());
            var statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
            statistics.setStatisticsEnabled(true);
            statistics.clear();
            try {
                assertThat(pessoas.listarGerentes(filter, PageRequest.of(0, 20)).items()).hasSize(2);
                assertThat(statistics.getEntityStatistics(Setor.class.getName()).getLoadCount()).isZero();
            } finally {
                statistics.setStatisticsEnabled(false);
                statistics.clear();
            }
        }

        @Test
        void shouldRejectInvalidPersonQueryParametersWithoutSensitiveFilters() {
            var filter = new PessoaFiltro(null, null, null);
            assertThatThrownBy(() -> pessoas.listarGerentes(filter, Pageable.unpaged())).isInstanceOf(ConsultaPessoaInvalidaException.class);
            assertThatThrownBy(() -> pessoas.listarGerentes(filter, PageRequest.of(0, 101))).isInstanceOf(ConsultaPessoaInvalidaException.class);
            assertThatThrownBy(() -> pessoas.listarGerentes(filter, PageRequest.of(Integer.MAX_VALUE, 100)))
                    .isInstanceOf(ConsultaPessoaInvalidaException.class);
            for (var property : List.of("cpf", "emailCorporativo", "setor.nome", "unknown")) {
                assertThatThrownBy(() -> pessoas.listarGerentes(filter, PageRequest.of(0, 20, Sort.by(property))))
                        .isInstanceOf(ConsultaPessoaInvalidaException.class);
            }
            assertThatThrownBy(() -> pessoas.listarColaboradores(new PessoaFiltro("N".repeat(151), null, null), PageRequest.of(0, 20)))
                    .isInstanceOf(jakarta.validation.ConstraintViolationException.class);
            assertThatThrownBy(() -> pessoas.listarGerentes(null, PageRequest.of(0, 20)))
                    .isInstanceOf(jakarta.validation.ConstraintViolationException.class);
            assertThatThrownBy(() -> pessoas.buscarGerentePorId(null)).isInstanceOf(jakarta.validation.ConstraintViolationException.class);
        }

        @Test
        void shouldUpdateNonSensitiveDataPreservingAllOtherFieldsAndHistoricalInactiveSector() {
            var origem = novoSetor(SituacaoSetor.ATIVO);
            var created = gerente("52998224725", "update@empresa.example.com", "P_UPDATE", origem.id());
            var before = pessoas.buscarGerentePorId(created.id());
            setores.alterarSituacao(origem.id(), origem.versao(), new SituacaoRequest(SituacaoSetor.INATIVO));
            var request = new GerenteDadosNaoSensiveisRequest(" Nome novo ", " Cargo novo ", origem.id(), admissao.plusDays(1), "1132345678");
            var after = pessoas.atualizarGerente(before.id(), before.versao(), request);
            assertThat(after.nome()).isEqualTo("Nome novo");
            assertThat(after.cargo()).isEqualTo("Cargo novo");
            assertThat(after.telefone()).isEqualTo("+551132345678");
            assertThat(after.dataAdmissao()).isEqualTo(admissao.plusDays(1));
            assertThat(after.versao()).isEqualTo(before.versao() + 1);
            assertThat(after).usingRecursiveComparison().ignoringFields("nome", "cargo", "telefone", "dataAdmissao", "versao").isEqualTo(before);
            assertThat(pessoas.buscarGerentePorId(before.id())).isEqualTo(after);
            Long integracao = inTransaction(em -> em.find(Pessoa.class, before.id()).getVersaoIntegracao());
            assertThat(integracao).isEqualTo(1L);
            assertThat(pessoas.atualizarGerente(after.id(), after.versao(), request)).isEqualTo(after);
            assertThatThrownBy(() -> pessoas.atualizarGerente(after.id(), before.versao(), request))
                    .isInstanceOf(VersaoPessoaDesatualizadaException.class);
        }

        @Test
        void shouldTransferEmployeeOnlyToActiveDestinationAndKeepOriginalOnFailure() {
            var origem = novoSetor(SituacaoSetor.ATIVO);
            var destino = novoSetor(SituacaoSetor.ATIVO);
            var inactive = novoSetor(SituacaoSetor.INATIVO);
            var created = pessoas.cadastrarColaborador(new ColaboradorCreateRequest("Colaborador", "52998224725",
                    "transfer@empresa.example.com", "P_TRANSFER", "Cargo", origem.id(), admissao, null, SituacaoPessoa.ATIVO));
            pessoasCriadas.add(created.id());
            var before = pessoas.buscarColaboradorPorId(created.id());
            for (var id : List.of(inactive.id(), UUID.randomUUID())) {
                assertThatThrownBy(() -> pessoas.atualizarColaborador(before.id(), before.versao(),
                        new ColaboradorDadosNaoSensiveisRequest("Alterado", "Cargo", id, admissao, null)))
                        .isInstanceOf(id.equals(inactive.id()) ? SetorInativoException.class : SetorNaoEncontradoException.class);
                assertThat(pessoas.buscarColaboradorPorId(before.id())).isEqualTo(before);
            }
            assertThatThrownBy(() -> pessoas.atualizarColaborador(before.id(), before.versao(),
                    new ColaboradorDadosNaoSensiveisRequest("Nome", "Cargo", null, admissao, null)))
                    .isInstanceOf(jakarta.validation.ConstraintViolationException.class);
            assertThatThrownBy(() -> pessoas.atualizarGerente(before.id(), before.versao(),
                    new GerenteDadosNaoSensiveisRequest("Nome", "Cargo", null, admissao, null)))
                    .isInstanceOf(PessoaNaoEncontradaException.class);
            var after = pessoas.atualizarColaborador(before.id(), before.versao(),
                    new ColaboradorDadosNaoSensiveisRequest(before.nome(), before.cargo(), destino.id(), admissao, null));
            assertThat(after.setorId()).isEqualTo(destino.id());
            assertThat(after.versao()).isEqualTo(before.versao() + 1);
            assertThat(pessoas.buscarColaboradorPorId(after.id())).isEqualTo(after);
        }

        @Test
        void shouldAllowManagerToRemoveAssociationAndRollbackRealFailedUpdate() {
            var setor = novoSetor(SituacaoSetor.ATIVO);
            var created = gerente("52998224725", "remove@empresa.example.com", "P_REMOVE", setor.id());
            var before = pessoas.buscarGerentePorId(created.id());
            assertThatThrownBy(() -> pessoas.atualizarGerente(before.id(), before.versao(),
                    new GerenteDadosNaoSensiveisRequest("Nome" + (char) 0 + "Inválido", "Cargo", null, admissao, null)))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThat(pessoas.buscarGerentePorId(before.id())).isEqualTo(before);
            assertThatThrownBy(() -> pessoas.atualizarGerente(before.id(), null,
                    new GerenteDadosNaoSensiveisRequest("Nome", "Cargo", null, admissao, null)))
                    .isInstanceOf(jakarta.validation.ConstraintViolationException.class);
            assertThatThrownBy(() -> pessoas.atualizarGerente(before.id(), -1L,
                    new GerenteDadosNaoSensiveisRequest("Nome", "Cargo", null, admissao, null)))
                    .isInstanceOf(jakarta.validation.ConstraintViolationException.class);
            var after = pessoas.atualizarGerente(before.id(), before.versao(),
                    new GerenteDadosNaoSensiveisRequest(before.nome(), before.cargo(), null, admissao, null));
            assertThat(after.setorId()).isNull();
            assertThat(after.versao()).isEqualTo(before.versao() + 1);
        }

        private SetorResponse novoSetor(SituacaoSetor situacao) {
            var setor = setores.cadastrar(new SetorCreateRequest("Pessoas", "P_SET_" + setoresCriados.size(), null, situacao));
            setoresCriados.add(setor.id());
            return setores.buscarPorId(setor.id());
        }

        private PessoaResponse gerente(String cpf, String email, String matricula, UUID setorId) {
            var response = pessoas.cadastrarGerente(new GerenteCreateRequest("Gerente", cpf, email, matricula, "Cargo",
                    setorId, admissao, null, SituacaoPessoa.ATIVO));
            pessoasCriadas.add(response.id());
            return response;
        }
    }

    @Autowired
    private PlatformTransactionManager transactionManager;

    private record ServiceAttempt(UUID id, RuntimeException failure) { }

    private List<ServiceAttempt> contend(Function<EntityManager, UUID> firstOperation,
            Function<EntityManager, UUID> secondOperation) throws Exception {
        var firstFlushed = new CountDownLatch(1);
        var allowFirstCommit = new CountDownLatch(1);
        var secondStarted = new CountDownLatch(1);
        var firstPid = new AtomicInteger();
        var secondPid = new AtomicInteger();
        var executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(() -> attempt(firstOperation, firstPid, null, firstFlushed, allowFirstCommit));
            await(firstFlushed);
            var second = executor.submit(() -> attempt(secondOperation, secondPid, secondStarted, null, null));
            await(secondStarted);
            assertThat(firstPid.get()).isPositive().isNotEqualTo(secondPid.get());
            assertThat(secondPid.get()).isPositive();
            // O primeiro flush mantém a escrita não confirmada. A segunda transação
            // precisa disputar o índice UNIQUE ou a linha antes da liberação do commit.
            awaitDatabaseBlocking(firstPid.get(), secondPid.get(), second);
            allowFirstCommit.countDown();
            return List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS));
        } finally {
            allowFirstCommit.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        }
    }

    private ServiceAttempt attempt(Function<EntityManager, UUID> operation, AtomicInteger pid,
            CountDownLatch started, CountDownLatch flushed, CountDownLatch allowCommit) {
        var transaction = new TransactionTemplate(transactionManager);
        transaction.setTimeout(25);
        try {
            var id = transaction.execute(status -> {
                var em = java.util.Objects.requireNonNull(
                        EntityManagerFactoryUtils.getTransactionalEntityManager(entityManagerFactory));
                em.createNativeQuery("set local lock_timeout = '15s'").executeUpdate();
                em.createNativeQuery("set local statement_timeout = '20s'").executeUpdate();
                pid.set(((Number) em.createNativeQuery("select pg_backend_pid()").getSingleResult()).intValue());
                if (started != null) {
                    started.countDown();
                }
                var result = operation.apply(em);
                if (flushed != null) {
                    flushed.countDown();
                    await(allowCommit);
                }
                return result;
            });
            return new ServiceAttempt(id, null);
        } catch (RuntimeException exception) {
            return new ServiceAttempt(null, exception);
        }
    }

    private void awaitDatabaseBlocking(int holderPid, int waiterPid, Future<ServiceAttempt> waiter) throws Exception {
        try (var connection = dataSource.getConnection();
                var statement = connection.prepareStatement("select ? = any(pg_blocking_pids(?))")) {
            statement.setInt(1, holderPid);
            statement.setInt(2, waiterPid);
            statement.setQueryTimeout(5);
            var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            do {
                try (var result = statement.executeQuery()) {
                    result.next();
                    if (result.getBoolean(1)) {
                        return;
                    }
                }
                if (waiter.isDone()) {
                    throw new AssertionError("A operação terminou sem disputar o bloqueio PostgreSQL: " + waiter.get());
                }
            } while (System.nanoTime() < deadline);
            throw new AssertionError("O bloqueio esperado não foi observado dentro do timeout.");
        }
    }

    private void await(CountDownLatch latch) {
        try {
            if (!latch.await(20, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timeout na coordenação concorrente.");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Coordenação concorrente interrompida.", exception);
        }
    }

    @Nested
    class PessoaServiceConcurrency {
        @Autowired private PessoaService pessoas;
        @Autowired private SetorService setores;
        private final ConcurrentLinkedQueue<UUID> pessoaIds = new ConcurrentLinkedQueue<>();
        private final ConcurrentLinkedQueue<UUID> setorIds = new ConcurrentLinkedQueue<>();
        private final LocalDate admissao = LocalDate.of(2027, 1, 15);

        @AfterEach
        void cleanup() {
            inTransaction(em -> {
                pessoaIds.forEach(id -> { var row = em.find(Pessoa.class, id); if (row != null) { em.remove(row); } });
                em.flush();
                setorIds.forEach(id -> { var row = em.find(Setor.class, id); if (row != null) { em.remove(row); } });
                return null;
            });
        }

        @ParameterizedTest
        @ValueSource(ints = {0, 1, 2})
        void shouldRejectDuplicateAcrossRolesThroughDatabaseWithoutLeakingPersonalData(int key) throws Exception {
            var setor = setor();
            var context = (ch.qos.logback.classic.LoggerContext) org.slf4j.LoggerFactory.getILoggerFactory();
            var root = context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
            var appender = new ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>();
            appender.list = new java.util.concurrent.CopyOnWriteArrayList<>();
            appender.setContext(context);
            appender.start();
            root.addAppender(appender);
            try {
                var attempts = contend(em -> cadastrarGerente(), em -> {
                    var response = pessoas.cadastrarColaborador(new ColaboradorCreateRequest("Privado Segundo",
                            key == 0 ? "52998224725" : "11144477735",
                            key == 2 ? "privado.primeiro@empresa.example.com" : "privado.segundo@empresa.example.com",
                            key == 1 ? "PRIVADO_PRIMEIRO" : "PRIVADO_SEGUNDO", "Cargo privado", setor.id(), admissao,
                            "+5511987654321", SituacaoPessoa.ATIVO));
                    pessoaIds.add(response.id());
                    return response.id();
                });
                assertThat(attempts.getFirst().failure()).isNull();
                assertThat(attempts.getLast().failure()).isInstanceOf(DadosPessoaDuplicadosException.class);
                var failure = (DadosPessoaDuplicadosException) attempts.getLast().failure();
                assertThat(failure.getCodigo()).isEqualTo(List.of("CPF_DUPLICADO", "MATRICULA_DUPLICADA", "EMAIL_DUPLICADO").get(key));
                assertDatabaseUniqueFailure(failure, List.of("uk_pessoas_cpf", "uk_pessoas_matricula", "uk_pessoas_email_corporativo").get(key));
                var persisted = pessoas.buscarGerentePorId(attempts.getFirst().id());
                assertThat(persisted.cpf()).isEqualTo("52998224725");
                Long total = inTransaction(em -> em.createQuery("select count(p) from Pessoa p where p.matricula in :matriculas", Long.class)
                        .setParameter("matriculas", List.of("PRIVADO_PRIMEIRO", "PRIVADO_SEGUNDO")).getSingleResult());
                assertThat(total).isEqualTo(1);
                var logs = appender.list.stream().map(event -> event.getFormattedMessage()
                        + (event.getThrowableProxy() == null ? "" : ch.qos.logback.classic.spi.ThrowableProxyUtil.asString(event.getThrowableProxy()))
                        + event.getMDCPropertyMap()).collect(java.util.stream.Collectors.joining("\n"));
                assertThat(logs).contains(failure.getCodigo()).doesNotContain("52998224725", "11144477735",
                        "privado.primeiro@empresa.example.com", "privado.segundo@empresa.example.com", "PRIVADO_PRIMEIRO",
                        "PRIVADO_SEGUNDO", "Privado Primeiro", "Privado Segundo", "Cargo privado", "+5511987654321");
            } finally {
                root.detachAppender(appender);
                appender.stop();
            }
        }

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void shouldRejectStaleUpdateAfterWaitingEvenWhenSecondOperationIsNoop(boolean noop) throws Exception {
            var id = cadastrarGerente();
            var before = pessoas.buscarGerentePorId(id);
            var attempts = contend(em -> pessoas.atualizarGerente(id, before.versao(),
                            new GerenteDadosNaoSensiveisRequest("Primeiro confirmado", before.cargo(), null, admissao, null)).id(),
                    em -> pessoas.atualizarGerente(id, before.versao(),
                            new GerenteDadosNaoSensiveisRequest(noop ? "Primeiro confirmado" : "Segundo rejeitado", before.cargo(), null, admissao, null)).id());
            assertThat(attempts.getFirst().failure()).isNull();
            assertThat(attempts.getLast().failure()).isInstanceOf(VersaoPessoaDesatualizadaException.class);
            var after = pessoas.buscarGerentePorId(id);
            assertThat(after.nome()).isEqualTo("Primeiro confirmado");
            assertThat(after.versao()).isEqualTo(before.versao() + 1);
            assertThat(after.cpf()).isEqualTo(before.cpf());
            assertThat(after.papel()).isEqualTo(before.papel());
        }

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void shouldSerializeRealRegistrationWithInactivationInBothOrders(boolean associationFirst) throws Exception {
            var setor = setor();
            Function<EntityManager, UUID> create = em -> {
                var response = pessoas.cadastrarColaborador(new ColaboradorCreateRequest("Colaborador real", "52998224725",
                        "real@empresa.example.com", "REAL_CREATE", "Cargo", setor.id(), admissao, null, SituacaoPessoa.ATIVO));
                pessoaIds.add(response.id());
                return response.id();
            };
            Function<EntityManager, UUID> inactivate = em -> setores.alterarSituacao(setor.id(), setor.versao(),
                    new SituacaoRequest(SituacaoSetor.INATIVO)).id();
            var attempts = contend(associationFirst ? create : inactivate, associationFirst ? inactivate : create);
            assertThat(attempts.getFirst().failure()).isNull();
            if (associationFirst) {
                assertThat(attempts.getLast().failure()).isNull();
                assertThat(pessoas.buscarColaboradorPorId(attempts.getFirst().id()).setorId()).isEqualTo(setor.id());
            } else {
                assertThat(attempts.getLast().failure()).isInstanceOf(SetorInativoException.class);
                Long count = inTransaction(em -> em.createQuery("select count(p) from Pessoa p where p.matricula = 'REAL_CREATE'", Long.class).getSingleResult());
                assertThat(count).isZero();
            }
            assertThat(setores.buscarPorId(setor.id()).situacao()).isEqualTo(SituacaoSetor.INATIVO);
        }

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void shouldSerializeRealTransferWithDestinationInactivationAndPreservePreviousLink(boolean transferFirst) throws Exception {
            var origem = setor();
            var destino = setor();
            var response = pessoas.cadastrarColaborador(new ColaboradorCreateRequest("Transferência real", "52998224725",
                    "transfer.real@empresa.example.com", "REAL_TRANSFER", "Cargo", origem.id(), admissao, null, SituacaoPessoa.ATIVO));
            pessoaIds.add(response.id());
            var before = pessoas.buscarColaboradorPorId(response.id());
            Function<EntityManager, UUID> transfer = em -> pessoas.atualizarColaborador(before.id(), before.versao(),
                    new ColaboradorDadosNaoSensiveisRequest(before.nome(), before.cargo(), destino.id(), admissao, null)).id();
            Function<EntityManager, UUID> inactivate = em -> setores.alterarSituacao(destino.id(), destino.versao(),
                    new SituacaoRequest(SituacaoSetor.INATIVO)).id();
            var attempts = contend(transferFirst ? transfer : inactivate, transferFirst ? inactivate : transfer);
            assertThat(attempts.getFirst().failure()).isNull();
            var after = pessoas.buscarColaboradorPorId(before.id());
            if (transferFirst) {
                assertThat(attempts.getLast().failure()).isNull();
                assertThat(after.setorId()).isEqualTo(destino.id());
                assertThat(after.versao()).isEqualTo(before.versao() + 1);
            } else {
                assertThat(attempts.getLast().failure()).isInstanceOf(SetorInativoException.class);
                assertThat(after).isEqualTo(before);
            }
            assertThat(setores.buscarPorId(destino.id()).situacao()).isEqualTo(SituacaoSetor.INATIVO);
            assertThat(setores.buscarPorId(origem.id()).situacao()).isEqualTo(SituacaoSetor.ATIVO);
        }

        private UUID cadastrarGerente() {
            var response = pessoas.cadastrarGerente(new GerenteCreateRequest("Privado Primeiro", "52998224725",
                    "privado.primeiro@empresa.example.com", "PRIVADO_PRIMEIRO", "Cargo privado", null, admissao,
                    "+5511987654321", SituacaoPessoa.ATIVO));
            pessoaIds.add(response.id());
            return response.id();
        }
        private SetorResponse setor() {
            var response = setores.cadastrar(new SetorCreateRequest("Concorrência pessoas", "PC_" + setorIds.size(), null, SituacaoSetor.ATIVO));
            setorIds.add(response.id());
            return setores.buscarPorId(response.id());
        }
        private void assertDatabaseUniqueFailure(Throwable failure, String constraint) {
            for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation) {
                    assertThat(violation.getConstraintName()).isEqualTo(constraint);
                    assertThat(violation.getSQLState()).isEqualTo("23505");
                    return;
                }
            }
            throw new AssertionError("Violação PostgreSQL esperada não encontrada.");
        }
    }

    @Nested
    class OutboxPersistence {
        @Autowired private br.com.portalcolaborador.colaborador.outbox.RegistroOutbox registro;
        @Autowired private br.com.portalcolaborador.colaborador.outbox.OutboxRepository outbox;
        @Autowired private PessoaRepository pessoas;
        private UUID pessoaId;
        @AfterEach
        void cleanup() {
            if (pessoaId != null) {
                inTransaction(em -> {
                    em.createNativeQuery("delete from eventos_outbox where pessoa_id = :id").setParameter("id", pessoaId).executeUpdate();
                    em.remove(em.find(Pessoa.class, pessoaId)); return null;
                });
            }
        }
        private void seed() {
            pessoaId = inTransaction(em -> {
                var p = new Pessoa("Outbox", "52998224725", "outbox@empresa.example.com", "OUTBOX_TEST", "Cargo", null,
                        LocalDate.of(2026, 1, 15), null, SituacaoPessoa.ATIVO, PapelPessoa.GERENTE);
                em.persist(p); return p.getId();
            });
        }
        private br.com.portalcolaborador.colaborador.outbox.EventoOutbox register() {
            return new TransactionTemplate(transactionManager).execute(status -> registro.registrarCadastro(pessoas.findById(pessoaId).orElseThrow()));
        }
        @Test
        void shouldPersistImmutablePayloadAndValidateActualSerializedContract() {
            seed();
            var created = register();
            var persisted = outbox.findById(created.getEventId()).orElseThrow();
            assertThat(persisted.getPessoaId()).isEqualTo(pessoaId);
            assertThat(persisted.getVersaoIntegracao()).isEqualTo(1L);
            assertThat(persisted.getEstado()).isEqualTo("PENDENTE");
            assertThat(persisted.getRegistradoEm()).isNotNull();
            assertThat(br.com.portalcolaborador.colaborador.contracts.CadastroEventContract.validate(persisted.getPayload(), true)).isEmpty();
            assertThat(persisted.getPayload()).doesNotContain("52998224725", "OUTBOX_TEST", "senha", "telefone");
            assertThatThrownBy(this::register).isInstanceOf(DataIntegrityViolationException.class);
            assertThat(outbox.findById(created.getEventId())).isPresent();
            assertThatThrownBy(() -> inTransaction(em -> em.createNativeQuery(
                    "update eventos_outbox set payload = jsonb_set(payload, '{data,emailCorporativo}', '\"outro@empresa.example.com\"') where event_id = :id")
                    .setParameter("id", created.getEventId()).executeUpdate())).isInstanceOf(PersistenceException.class);
            assertThat(outbox.findById(created.getEventId()).orElseThrow().getPayload()).isEqualTo(persisted.getPayload());
        }
        @Test
        void shouldRequireExistingTransactionAndRollbackRegisteredEvent() {
            seed();
            assertThatThrownBy(() -> registro.registrarCadastro(pessoas.findById(pessoaId).orElseThrow()))
                    .isInstanceOf(org.springframework.transaction.IllegalTransactionStateException.class);
            var id = new java.util.concurrent.atomic.AtomicReference<UUID>();
            assertThatThrownBy(() -> new TransactionTemplate(transactionManager).execute(status -> {
                id.set(registro.registrarCadastro(pessoas.findById(pessoaId).orElseThrow()).getEventId());
                throw new IllegalStateException("Falha posterior ao registro.");
            })).isInstanceOf(IllegalStateException.class);
            assertThat(outbox.findById(id.get())).isEmpty();
            assertThat(register().getEventId()).isNotNull();
        }
    }

    @Nested
    class IdempotenciaPersistence {
        @Autowired private br.com.portalcolaborador.colaborador.idempotencia.IdempotenciaComandos comandos;
        @Autowired private br.com.portalcolaborador.colaborador.idempotencia.LimpezaIdempotencia limpeza;
        @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;
        private final UUID ator = UUID.randomUUID();
        @AfterEach
        void cleanup() { jdbc.update("delete from comandos_idempotentes where ator_id = ?", ator); }
        @Test
        void shouldReplayOriginalResultRejectDivergentInputAndRollbackReservation() {
            var context = new br.com.portalcolaborador.colaborador.idempotencia.ContextoComando(ator, UUID.randomUUID());
            var scope = br.com.portalcolaborador.colaborador.idempotencia.IdentidadeComando.setor(context);
            var input = new SetorCreateRequest("Nome", "IDEMP", null, SituacaoSetor.ATIVO);
            var expected = new SetorResponse(UUID.randomUUID(), "Nome", "IDEMP", null, SituacaoSetor.ATIVO, Instant.parse("2026-12-11T15:00:00Z"), 0L);
            var tx = new TransactionTemplate(transactionManager);
            SetorResponse original = tx.execute(status -> comandos.executar(scope, input, null, SetorResponse.class, () -> expected));
            assertThat(original).isEqualTo(expected);
            SetorResponse repeated = tx.execute(status -> comandos.executar(scope, input, null, SetorResponse.class,
                    () -> { throw new AssertionError("Mutação não deve repetir."); }));
            assertThat(repeated).isEqualTo(expected);
            assertThatThrownBy(() -> tx.execute(status -> comandos.executar(scope,
                    new SetorCreateRequest("Outro", "IDEMP", null, SituacaoSetor.ATIVO), null, SetorResponse.class, () -> expected)))
                    .isInstanceOf(br.com.portalcolaborador.colaborador.idempotencia.ChaveIdempotenciaConflitanteException.class);
            var failedScope = br.com.portalcolaborador.colaborador.idempotencia.IdentidadeComando.setor(
                    new br.com.portalcolaborador.colaborador.idempotencia.ContextoComando(ator, UUID.randomUUID()));
            assertThatThrownBy(() -> tx.execute(status -> comandos.executar(failedScope, input, null, SetorResponse.class,
                    () -> { throw new IllegalStateException("Falha de negócio sintética."); }))).isInstanceOf(IllegalStateException.class);
            Integer count = jdbc.queryForObject("select count(*) from comandos_idempotentes where ator_id = ?", Integer.class, ator);
            assertThat(count).isEqualTo(1);
            SetorResponse retried = tx.execute(status -> comandos.executar(failedScope, input, null, SetorResponse.class, () -> expected));
            assertThat(retried).isEqualTo(expected);
        }
        @Test
        void shouldShareJpaConnectionAndKeepPendingOrUnexpiredResultsDuringCleanup() {
            var context = new br.com.portalcolaborador.colaborador.idempotencia.ContextoComando(ator, UUID.randomUUID());
            var scope = br.com.portalcolaborador.colaborador.idempotencia.IdentidadeComando.setor(context);
            var input = new SetorCreateRequest("Nome", "IDEMP", null, SituacaoSetor.ATIVO);
            var tx = new TransactionTemplate(transactionManager);
            tx.execute(status -> {
                var em = EntityManagerFactoryUtils.getTransactionalEntityManager(entityManagerFactory);
                int jpaPid = ((Number) java.util.Objects.requireNonNull(em).createNativeQuery("select pg_backend_pid()").getSingleResult()).intValue();
                assertThat(jdbc.queryForObject("select pg_backend_pid()", Integer.class)).isEqualTo(jpaPid);
                return comandos.executar(scope, input, null, SetorResponse.class, () -> new SetorResponse(UUID.randomUUID(), "Nome", "IDEMP", null,
                        SituacaoSetor.ATIVO, Instant.now(), 0L));
            });
            jdbc.update("insert into comandos_idempotentes (id,ator_id,metodo,recurso,chave,hash_entrada,tipo_resultado,estado,criado_em) values (?,?,'POST','setores',?,?,'SETOR','PENDENTE',CURRENT_TIMESTAMP)",
                    UUID.randomUUID(), ator, UUID.randomUUID(), "a".repeat(64));
            assertThat(limpeza.limparLote(100)).isZero();
            jdbc.update("update comandos_idempotentes set concluido_em = CURRENT_TIMESTAMP - INTERVAL '9 days', expira_em = CURRENT_TIMESTAMP - INTERVAL '1 day' where ator_id = ? and estado = 'CONCLUIDA'", ator);
            assertThat(limpeza.limparLote(100)).isEqualTo(1);
            assertThat(jdbc.queryForObject("select count(*) from comandos_idempotentes where ator_id = ? and estado = 'PENDENTE'", Integer.class, ator)).isEqualTo(1);
        }
    }

    @Nested
    class ComandosApplication {
        @Autowired private ComandosCadastrais comandos;
        @Autowired private PessoaService pessoas;
        @Autowired private SetorService setores;
        @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;
        private final UUID ator = UUID.randomUUID();
        private final List<UUID> pessoaIds = new ArrayList<>();
        private final List<UUID> setorIds = new ArrayList<>();
        private final LocalDate admissao = LocalDate.of(2026, 1, 15);
        @AfterEach
        void cleanup() {
            jdbc.update("delete from comandos_idempotentes where ator_id = ?", ator);
            inTransaction(em -> {
                pessoaIds.forEach(id -> {
                    em.createNativeQuery("delete from eventos_outbox where pessoa_id = :id").setParameter("id", id).executeUpdate();
                    em.remove(em.find(Pessoa.class, id));
                });
                em.flush();
                setorIds.forEach(id -> em.remove(em.find(Setor.class, id)));
                return null;
            });
        }
        private ContextoComando contexto() { return new ContextoComando(ator, UUID.randomUUID()); }
        private GerenteCreateRequest request(String matricula) {
            return new GerenteCreateRequest("Pessoa orquestrada", "52998224725", "app@empresa.example.com", matricula,
                    "Cargo", null, admissao, null, SituacaoPessoa.ATIVO);
        }
        @Test
        void shouldCommitPersonOutboxAndOriginalResultThenReplayWithoutRepeatingMutation() {
            var context = contexto();
            var input = request("APP_CREATE");
            var created = comandos.cadastrarGerente(context, input);
            pessoaIds.add(created.id());
            assertThat(comandos.cadastrarGerente(context, input)).isEqualTo(created);
            assertThat(jdbc.queryForObject("select count(*) from eventos_outbox where pessoa_id = ?", Integer.class, created.id())).isEqualTo(1);
            assertThat(jdbc.queryForObject("select count(*) from comandos_idempotentes where ator_id = ?", Integer.class, ator)).isEqualTo(1);
            var detail = pessoas.buscarGerentePorId(created.id());
            pessoas.atualizarGerente(created.id(), detail.versao(), new GerenteDadosNaoSensiveisRequest("Nome posterior", "Cargo", null, admissao, null));
            assertThat(comandos.cadastrarGerente(context, input)).isEqualTo(created);
            assertThatThrownBy(() -> comandos.cadastrarGerente(context, request("APP_DIVERGE")))
                    .isInstanceOf(br.com.portalcolaborador.colaborador.idempotencia.ChaveIdempotenciaConflitanteException.class);
        }
        @Test
        void shouldReplayUpdateBeforeStaleVersionCheckAndKeepItsSnapshotAfterLaterMutation() {
            var created = comandos.cadastrarGerente(contexto(), request("APP_UPDATE"));
            pessoaIds.add(created.id());
            var context = contexto();
            var input = new GerenteDadosNaoSensiveisRequest("Nome atualizado", "Cargo", null, admissao, null);
            var updated = comandos.atualizarGerente(context, created.id(), created.versao(), input);
            assertThat(comandos.atualizarGerente(context, created.id(), created.versao(), input)).isEqualTo(updated);
            assertThat(pessoas.buscarGerentePorId(created.id()).versao()).isEqualTo(updated.versao());
            pessoas.atualizarGerente(created.id(), updated.versao(), new GerenteDadosNaoSensiveisRequest("Outro nome posterior", "Cargo", null, admissao, null));
            assertThat(comandos.atualizarGerente(context, created.id(), created.versao(), input)).isEqualTo(updated);
            assertThat(jdbc.queryForObject("select count(*) from eventos_outbox where pessoa_id = ?", Integer.class, created.id())).isEqualTo(1);
            Long integration = inTransaction(em -> em.find(Pessoa.class, created.id()).getVersaoIntegracao());
            assertThat(integration).isEqualTo(1L);
        }
        @Test
        void shouldOrchestrateEmployeeAndSectorWithoutGeneratingSectorOrUpdateEvents() {
            var sectorContext = contexto();
            var sectorInput = new SetorCreateRequest("Setor APP", "APP_SETOR", null, SituacaoSetor.ATIVO);
            var sector = comandos.cadastrarSetor(sectorContext, sectorInput);
            setorIds.add(sector.id());
            assertThat(comandos.cadastrarSetor(sectorContext, sectorInput)).isEqualTo(sector);
            assertThat(jdbc.queryForObject("select count(*) from eventos_outbox where pessoa_id = ?", Integer.class, sector.id())).isZero();
            var context = contexto();
            var input = new ColaboradorCreateRequest("Colaborador", "52998224725", "col@empresa.example.com", "APP_COL",
                    "Cargo", sector.id(), admissao, null, SituacaoPessoa.ATIVO);
            var employee = comandos.cadastrarColaborador(context, input);
            pessoaIds.add(employee.id());
            assertThat(comandos.cadastrarColaborador(context, input)).isEqualTo(employee);
            var updateContext = contexto();
            var update = new ColaboradorDadosNaoSensiveisRequest("Novo", "Cargo", sector.id(), admissao, null);
            var result = comandos.atualizarColaborador(updateContext, employee.id(), employee.versao(), update);
            assertThat(comandos.atualizarColaborador(updateContext, employee.id(), employee.versao(), update)).isEqualTo(result);
            assertThat(jdbc.queryForObject("select count(*) from eventos_outbox where pessoa_id = ?", Integer.class, employee.id())).isEqualTo(1);
        }
    }

    @Nested
    class AtomicidadeComandos {
        @Autowired private br.com.portalcolaborador.colaborador.pessoa.config.DominiosCorporativos dominiosContrato;
        @Autowired private ComandosCadastrais comandos;
        @Autowired private PessoaService pessoas;
        @Autowired private br.com.portalcolaborador.colaborador.idempotencia.LimpezaIdempotencia limpeza;
        @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;
        private final UUID ator = UUID.randomUUID();
        private final java.util.Set<UUID> atores = java.util.concurrent.ConcurrentHashMap.newKeySet();
        private final java.util.Set<UUID> pessoaIds = java.util.concurrent.ConcurrentHashMap.newKeySet();
        private final java.util.Set<UUID> setorIds = java.util.concurrent.ConcurrentHashMap.newKeySet();
        private final java.util.Set<String> matriculas = java.util.concurrent.ConcurrentHashMap.newKeySet();
        private final LocalDate admissao = LocalDate.of(2026, 1, 15);
        @BeforeEach
        void trackActor() { atores.add(ator); }
        @AfterEach
        void cleanup() {
            matriculas.forEach(m -> pessoaIds.addAll(jdbc.query("select id from pessoas where matricula = ?",
                    (rs, row) -> rs.getObject(1, UUID.class), m)));
            atores.forEach(id -> jdbc.update("delete from comandos_idempotentes where ator_id = ?", id));
            inTransaction(em -> {
                pessoaIds.forEach(id -> {
                    em.createNativeQuery("delete from eventos_outbox where pessoa_id = :id").setParameter("id", id).executeUpdate();
                    var pessoa = em.find(Pessoa.class, id); if (pessoa != null) { em.remove(pessoa); }
                });
                em.flush();
                setorIds.forEach(id -> { var setor = em.find(Setor.class, id); if (setor != null) { em.remove(setor); } });
                return null;
            });
        }
        private GerenteCreateRequest input(String cpf, String email, String matricula, String nome) {
            matriculas.add(matricula);
            return new GerenteCreateRequest(nome, cpf, email, matricula, "Cargo privado", null, admissao,
                    "+5511987654321", SituacaoPessoa.ATIVO);
        }
        private PessoaResponse cadastrar(ContextoComando contexto, GerenteCreateRequest request) {
            var response = comandos.cadastrarGerente(contexto, request); pessoaIds.add(response.id()); return response;
        }
        @Test
        void shouldRollbackIncompatibleEmailWithoutOrphanReservationOrEvent() {
            var domains = dominiosContrato;
            var previous = domains.getDominiosPermitidos();
            var context = new ContextoComando(ator, UUID.randomUUID());
            var request = input("52998224725", "incompativel@empresa.example", "INVALID_EVENT", "Pessoa fictícia");
            domains.setDominiosPermitidos(List.of("empresa.example.com", "empresa.example"));
            try {
                assertThatThrownBy(() -> comandos.cadastrarGerente(context, request))
                        .isInstanceOf(br.com.portalcolaborador.colaborador.outbox.EmailIncompativelException.class);
                assertThat(jdbc.queryForObject("select count(*) from pessoas where matricula = ?", Integer.class, request.matricula())).isZero();
                assertThat(jdbc.queryForObject("select count(*) from comandos_idempotentes where ator_id = ?", Integer.class, ator)).isZero();
                assertThat(jdbc.queryForObject("select count(*) from eventos_outbox where payload->'data'->>'emailCorporativo' = ?", Integer.class, request.emailCorporativo())).isZero();
            } finally { domains.setDominiosPermitidos(previous); }
        }
        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void shouldCommitOnePersonAndEventUnderSameKeyAndRejectDivergentConcurrentPayload(boolean sameInput) throws Exception {
            var context = new ContextoComando(ator, UUID.randomUUID());
            var firstInput = input("52998224725", "atomic@empresa.example.com", "ATOMIC_CREATE", "Nome privado original");
            var secondInput = sameInput ? new GerenteCreateRequest(" " + firstInput.nome() + " ", "529.982.247-25",
                    " ATOMIC@EMPRESA.EXAMPLE.COM ", " atomic_create ", firstInput.cargo(), null, admissao, "11987654321", firstInput.situacao())
                    : input(firstInput.cpf(), firstInput.emailCorporativo(), firstInput.matricula(), "Outro nome privado");
            var firstResponse = new java.util.concurrent.atomic.AtomicReference<PessoaResponse>();
            var secondResponse = new java.util.concurrent.atomic.AtomicReference<PessoaResponse>();
            var loggerContext = (ch.qos.logback.classic.LoggerContext) org.slf4j.LoggerFactory.getILoggerFactory();
            var root = loggerContext.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
            var appender = new ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>();
            appender.list = new java.util.concurrent.CopyOnWriteArrayList<>(); appender.setContext(loggerContext); appender.start(); root.addAppender(appender);
            try {
                var attempts = contend(em -> { var result = cadastrar(context, firstInput); firstResponse.set(result); return result.id(); },
                        em -> { var result = cadastrar(context, secondInput); secondResponse.set(result); return result.id(); });
                assertThat(attempts.getFirst().failure()).isNull();
                if (sameInput) {
                    assertThat(attempts.getLast().failure()).isNull();
                    assertThat(attempts.getLast().id()).isEqualTo(attempts.getFirst().id());
                    assertThat(secondResponse.get()).isEqualTo(firstResponse.get());
                } else {
                    assertThat(attempts.getLast().failure()).isInstanceOf(br.com.portalcolaborador.colaborador.idempotencia.ChaveIdempotenciaConflitanteException.class);
                }
                var id = attempts.getFirst().id();
                assertThat(jdbc.queryForObject("select count(*) from pessoas where matricula = ?", Integer.class, firstInput.matricula())).isEqualTo(1);
                assertThat(jdbc.queryForObject("select count(*) from eventos_outbox where pessoa_id = ?", Integer.class, id)).isEqualTo(1);
                assertThat(jdbc.queryForObject("select count(*) from comandos_idempotentes where ator_id = ?", Integer.class, ator)).isEqualTo(1);
                var payload = jdbc.queryForObject("select payload::text from eventos_outbox where pessoa_id = ?", String.class, id);
                assertThat(br.com.portalcolaborador.colaborador.contracts.CadastroEventContract.validate(payload, true)).isEmpty();
                assertThat(payload).contains(firstInput.emailCorporativo()).doesNotContain(firstInput.cpf(), firstInput.matricula(), firstInput.nome(),
                        firstInput.telefone(), "senha", "token", "versaoIntegracao");
                var logs = appender.list.stream().map(event -> event.getFormattedMessage()
                        + (event.getThrowableProxy() == null ? "" : ch.qos.logback.classic.spi.ThrowableProxyUtil.asString(event.getThrowableProxy())))
                        .collect(java.util.stream.Collectors.joining("\n"));
                assertThat(logs).doesNotContain(firstInput.cpf(), firstInput.emailCorporativo(), firstInput.nome(), firstInput.telefone(), firstInput.matricula());
            } finally { root.detachAppender(appender); appender.stop(); }
        }
        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void shouldRollbackAllThreeRecordsOnRealOutboxOrResultConstraintFailureAndAllowRetry(boolean failOutbox) {
            var context = new ContextoComando(ator, UUID.randomUUID());
            var request = input("52998224725", "atomic.fail@empresa.example.com", "ATOMIC_FAIL", "Falha real");
            // Fault injection real e restrita à fixture: CHECK temporária, removida mesmo em falha.
            var table = failOutbox ? "eventos_outbox" : "comandos_idempotentes";
            var name = failOutbox ? "ck_it_outbox_fault" : "ck_it_result_fault";
            var predicate = failOutbox ? "payload->'data'->>'emailCorporativo' <> 'atomic.fail@empresa.example.com'"
                    : "resposta IS NULL OR resposta->>'matricula' <> 'ATOMIC_FAIL'";
            jdbc.execute("ALTER TABLE " + table + " ADD CONSTRAINT " + name + " CHECK (" + predicate + ") NOT VALID");
            var root = ((ch.qos.logback.classic.LoggerContext) org.slf4j.LoggerFactory.getILoggerFactory()).getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
            var captured = new ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>();
            captured.setContext(root.getLoggerContext()); captured.start(); root.addAppender(captured);
            try {
                assertThatThrownBy(() -> cadastrar(context, request)).isInstanceOf(DataIntegrityViolationException.class);
                assertThat(jdbc.queryForObject("select count(*) from pessoas where matricula = ?", Integer.class, request.matricula())).isZero();
                assertThat(jdbc.queryForObject("select count(*) from eventos_outbox where payload->'data'->>'emailCorporativo' = ?", Integer.class, request.emailCorporativo())).isZero();
                assertThat(jdbc.queryForObject("select count(*) from comandos_idempotentes where ator_id = ?", Integer.class, ator)).isZero();
                var messages = captured.list.stream().map(event -> event.getFormattedMessage()
                        + (event.getThrowableProxy() == null ? "" : ch.qos.logback.classic.spi.ThrowableProxyUtil.asString(event.getThrowableProxy())))
                        .collect(java.util.stream.Collectors.joining("\n"));
                assertThat(messages).doesNotContain(request.cpf(), request.emailCorporativo(), request.matricula(), request.nome(), request.telefone());
            } finally {
                try { jdbc.execute("ALTER TABLE " + table + " DROP CONSTRAINT " + name); }
                finally { root.detachAppender(captured); captured.stop(); }
            }
            var retried = cadastrar(context, request);
            assertThat(pessoas.buscarGerentePorId(retried.id()).id()).isEqualTo(retried.id());
            assertThat(jdbc.queryForObject("select count(*) from eventos_outbox where pessoa_id = ?", Integer.class, retried.id())).isEqualTo(1);
        }
        @Test
        void shouldRollbackBusinessFailureAndKeepActorAndResourceScopesIndependent() {
            var key = UUID.randomUUID();
            var context = new ContextoComando(ator, key);
            var bad = input("52998224725", "bad@outside.example.com", "ATOMIC_SCOPE", "Nome privado");
            assertThatThrownBy(() -> cadastrar(context, bad)).isInstanceOf(DominioCorporativoInvalidoException.class);
            assertThat(jdbc.queryForObject("select count(*) from comandos_idempotentes where ator_id = ?", Integer.class, ator)).isZero();
            var valid = input(bad.cpf(), "scope@empresa.example.com", bad.matricula(), bad.nome());
            var first = cadastrar(context, valid);
            var otherActor = UUID.randomUUID(); atores.add(otherActor);
            var otherContext = new ContextoComando(otherActor, key);
            assertThatThrownBy(() -> cadastrar(otherContext, valid)).isInstanceOf(DadosPessoaDuplicadosException.class);
            var second = cadastrar(otherContext, input("11144477735", "other@empresa.example.com", "ATOMIC_OTHER", "Outro privado"));
            assertThat(second.id()).isNotEqualTo(first.id());
            assertThat(comandos.cadastrarGerente(context, valid)).isEqualTo(first);
            var setor = comandos.cadastrarSetor(context, new SetorCreateRequest("Escopo independente", "ATOMIC_SCOPE", null, SituacaoSetor.ATIVO));
            setorIds.add(setor.id());
            assertThat(jdbc.queryForObject("select count(*) from comandos_idempotentes where ator_id = ?", Integer.class, ator)).isEqualTo(2);
            assertThat(jdbc.queryForObject("select count(*) from eventos_outbox where pessoa_id = ?", Integer.class, setor.id())).isZero();
        }
        @Test
        void shouldRetainExpiredPersonResultWhileOutboxPendingAndNeverRemovePendingOrProtectedResults() {
            var person = cadastrar(new ContextoComando(ator, UUID.randomUUID()),
                    input("52998224725", "retention@empresa.example.com", "ATOMIC_KEEP", "Retenção"));
            jdbc.update("update comandos_idempotentes set concluido_em = CURRENT_TIMESTAMP - INTERVAL '9 days', expira_em = CURRENT_TIMESTAMP - INTERVAL '1 day' where pessoa_id = ?", person.id());
            var setor = comandos.cadastrarSetor(new ContextoComando(ator, UUID.randomUUID()),
                    new SetorCreateRequest("Retenção", "ATOMIC_KEEP", null, SituacaoSetor.ATIVO));
            setorIds.add(setor.id());
            jdbc.update("insert into comandos_idempotentes(id,ator_id,metodo,recurso,chave,hash_entrada,tipo_resultado,estado,criado_em) values (?,?,'POST','setores',?,?,'SETOR','PENDENTE',CURRENT_TIMESTAMP - INTERVAL '10 days')",
                    UUID.randomUUID(), ator, UUID.randomUUID(), "b".repeat(64));
            assertThat(limpeza.limparLote(100)).isZero();
            assertThat(jdbc.queryForObject("select count(*) from comandos_idempotentes where ator_id = ?", Integer.class, ator)).isEqualTo(3);
            jdbc.update("update comandos_idempotentes set concluido_em = CURRENT_TIMESTAMP - INTERVAL '9 days', expira_em = CURRENT_TIMESTAMP - INTERVAL '1 day' where ator_id = ? and tipo_resultado = 'SETOR' and estado = 'CONCLUIDA'", ator);
            assertThat(limpeza.limparLote(100)).isEqualTo(1);
            assertThat(jdbc.queryForObject("select count(*) from comandos_idempotentes where ator_id = ?", Integer.class, ator)).isEqualTo(2);
        }
        @Test
        void shouldEvolveV2ToV4PreservingExistingPersonAndSector() {
            var schema = "m0204_" + UUID.randomUUID().toString().replace("-", "");
            var setorId = UUID.randomUUID(); var pessoaId = UUID.randomUUID();
            var created = OffsetDateTime.parse("2026-12-11T15:00:00Z");
            try {
                Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema)
                        .locations("classpath:db/migration").target("2").load().migrate();
                jdbc.update("insert into " + schema + ".setores(id,nome,sigla,situacao,criado_em,versao) values (?,'Anterior','BEFORE','ATIVO',?,3)", setorId, created);
                jdbc.update("insert into " + schema + ".pessoas(id,nome,cpf,email_corporativo,matricula,cargo,setor_id,data_admissao,situacao,papel,criado_em,versao,versao_integracao) values (?,'Anterior','52998224725','schema@empresa.example.com','BEFORE','Cargo',?,?,'ATIVO','GERENTE',?,4,1)", pessoaId, setorId, admissao, created);
                var migration = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema)
                        .locations("classpath:db/migration").target("4").load();
                migration.migrate();
                var versions = java.util.Arrays.stream(migration.info().applied()).filter(info -> info.getVersion() != null)
                        .map(info -> info.getVersion().getVersion()).toList();
                assertThat(versions).containsExactly("1", "2", "3", "4");
                assertThat(jdbc.queryForObject("select setor_id from " + schema + ".pessoas where id = ?", UUID.class, pessoaId)).isEqualTo(setorId);
                assertThat(jdbc.queryForObject("select versao from " + schema + ".pessoas where id = ?", Long.class, pessoaId)).isEqualTo(4L);
                assertThat(jdbc.queryForObject("select versao from " + schema + ".setores where id = ?", Long.class, setorId)).isEqualTo(3L);
                assertThat(jdbc.queryForObject("select count(*) from " + schema + ".eventos_outbox", Integer.class)).isZero();
                assertThat(jdbc.queryForObject("select count(*) from " + schema + ".comandos_idempotentes", Integer.class)).isZero();
            } finally { jdbc.execute("drop schema if exists " + schema + " cascade"); }
        }
    }

    @Test
    void shouldNotRegisterPreparedAdministrativeControllersOrSwaggerInNormalContext() throws Exception {
        assertThat(applicationHandlerMapping.getHandlerMethods().values()).isNotEmpty().noneSatisfy(handler ->
                assertThat(handler.getBeanType().getPackageName()).startsWith("br.com.portalcolaborador.http"));
        for (var path : List.of("/api/v1/setores", "/api/v1/colaboradores", "/api/v1/gerentes", "/api/v1/pessoas/me", "/v3/api-docs", "/swagger-ui/index.html")) {
            mvc.perform(get(path)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
        }
    }

    @Test
    void shouldPrepareUserDecoderAndClosedUserChainWithoutLogin() throws Exception {
        assertThat(applicationContext.getBean("decoderUsuario",org.springframework.security.oauth2.jwt.JwtDecoder.class)).isInstanceOf(br.com.portalcolaborador.colaborador.jwt.DecoderUsuarioRemoto.class);
        assertThat(applicationContext.getBeansOfType(org.springframework.security.web.SecurityFilterChain.class)).containsOnlyKeys("descobertaBloqueada","healthTecnico","usuariosHttp");
        for(String path:List.of("/login","/oauth2/token","/.well-known/openid-configuration")){mvc.perform(get(path)).andExpect(status().isUnauthorized());}
    }

    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("requestMappingHandlerMapping")
    private org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping applicationHandlerMapping;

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
