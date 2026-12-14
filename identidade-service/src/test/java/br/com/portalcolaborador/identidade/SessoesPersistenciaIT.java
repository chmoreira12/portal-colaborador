package br.com.portalcolaborador.identidade;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import br.com.portalcolaborador.identidade.conta.*;
import br.com.portalcolaborador.identidade.sessao.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest @ActiveProfiles("test") @Testcontainers
class SessoesPersistenciaIT {
    @Container @ServiceConnection static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.7")
        .withDatabaseName("sessoes_test").withUsername("teste").withPassword(UUID.randomUUID().toString());
    private static final Instant INICIO = Instant.parse("2026-12-14T12:00:00Z");
    @Autowired SessoesRepository repository;
    @Autowired ContaRepository contas;
    @Autowired ProtecaoPessoa protecao;
    @Autowired PlatformTransactionManager manager;
    @Autowired JdbcTemplate jdbc;
    @Autowired Flyway flyway;
    @Autowired javax.sql.DataSource dataSource;
    private UUID conta;
    private TransactionTemplate tx;

    @BeforeEach void preparar() {
        tx = new TransactionTemplate(manager);
        conta = tx.execute(status -> {
            var pessoa = UUID.randomUUID();protecao.bloquear(pessoa);
            return contas.saveAndFlush(new Conta(pessoa, pessoa+"@empresa.example.com", Papel.GERENTE, SituacaoCadastral.ATIVO, 1)).getId();
        });
    }
    @AfterEach void limpar() {
        jdbc.update("DELETE FROM refresh_tokens");jdbc.update("DELETE FROM sessoes");
        jdbc.update("DELETE FROM contas");jdbc.update("DELETE FROM protecoes_pessoa");
    }
    private Instant dia(int numero) { return INICIO.plus(Duration.ofDays(numero)); }
    private SessaoPersistida sessao() {
        return new SessaoPersistida(UUID.randomUUID(), conta, INICIO, INICIO, dia(7), dia(30), null, null);
    }
    private RefreshTokenPersistido token(UUID sessao, String hash) {
        return new RefreshTokenPersistido(UUID.randomUUID(), sessao, hash, INICIO, dia(7), null, null);
    }
    private void inserir(SessaoPersistida sessao) { tx.executeWithoutResult(status -> repository.inserir(sessao)); }
    private void inserir(RefreshTokenPersistido token) { tx.executeWithoutResult(status -> repository.inserir(token)); }
    private void rejeita(Runnable operacao, String state) {
        assertThatThrownBy(operacao::run).isInstanceOf(DataIntegrityViolationException.class).satisfies(error -> {
            var causa = ((DataIntegrityViolationException) error).getMostSpecificCause();
            assertThat(causa).isInstanceOf(java.sql.SQLException.class);
            assertThat(((java.sql.SQLException) causa).getSQLState()).isEqualTo(state);
        });
    }
    @Test void shouldApplyMigrationAndPersistIndependentSessionsForOneAccount() {
        assertThat(java.util.Arrays.stream(flyway.info().applied()).filter(i -> i.getVersion()!=null).map(i -> i.getVersion().getVersion())).contains("11");
        var primeira = sessao();var segunda = sessao();inserir(primeira);inserir(segunda);
        assertThat(repository.buscar(primeira.id())).contains(primeira);
        assertThat(repository.buscar(segunda.id())).contains(segunda);
        assertThat(repository.buscar(UUID.randomUUID())).isEmpty();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sessoes WHERE conta_id=?", Long.class, conta)).isEqualTo(2);
        assertThatThrownBy(() -> repository.inserir(sessao())).isInstanceOf(org.springframework.transaction.IllegalTransactionStateException.class);
    }
    @Test void shouldEnforceHashUniquenessAndCanonicalSha256Storage() {
        var sessao = sessao();inserir(sessao);var original = token(sessao.id(), "a".repeat(64));inserir(original);
        rejeita(() -> inserir(token(sessao.id(), original.hash())), "23505");
        for (var hash : List.of("nao-e-um-hash", "A".repeat(64), "a".repeat(63))) {
            rejeita(() -> inserir(token(sessao.id(), hash)), "23514");
        }
        rejeita(() -> inserir(token(sessao.id(), null)), "23502");
        assertThat(repository.historico(sessao.id())).containsExactly(original);
        assertThat(original.toString()).isEqualTo("REFRESH_PROTEGIDO");
    }
    @Test void shouldEnforceForeignKeysWithoutCascadingHistoryDeletion() {
        rejeita(() -> inserir(new SessaoPersistida(UUID.randomUUID(), UUID.randomUUID(), INICIO, INICIO, dia(7), dia(30), null, null)), "23503");
        rejeita(() -> inserir(token(UUID.randomUUID(), "b".repeat(64))), "23503");
        var sessao = sessao();inserir(sessao);inserir(token(sessao.id(), "b".repeat(64)));
        rejeita(() -> jdbc.update("DELETE FROM sessoes WHERE id=?", sessao.id()), "23503");
        rejeita(() -> jdbc.update("DELETE FROM contas WHERE id=?", conta), "23503");
        assertThat(repository.historico(sessao.id())).hasSize(1);
    }
    @Test void shouldRejectInvalidSessionTimesAndUnpairedRevocationMetadata() {
        for (var invalid : List.of(
            new SessaoPersistida(UUID.randomUUID(), conta, dia(1), INICIO, dia(7), dia(30), null, null),
            new SessaoPersistida(UUID.randomUUID(), conta, INICIO, dia(7), dia(7), dia(30), null, null),
            new SessaoPersistida(UUID.randomUUID(), conta, INICIO, INICIO, dia(31), dia(30), null, null),
            new SessaoPersistida(UUID.randomUUID(), conta, INICIO, INICIO, dia(7), dia(30), dia(1), null),
            new SessaoPersistida(UUID.randomUUID(), conta, INICIO, INICIO, dia(7), dia(30), null, "TESTE"),
            new SessaoPersistida(UUID.randomUUID(), conta, INICIO, INICIO, dia(7), dia(30), dia(-1), "TESTE"),
            new SessaoPersistida(UUID.randomUUID(), conta, INICIO, INICIO, dia(7), dia(30), dia(1), "motivo livre"))) {
            rejeita(() -> inserir(invalid), "23514");
        }
    }
    @Test void shouldKeepRefreshTimesWithinSessionAndValidateConsumptionAndRevocation() {
        var sessao = sessao();inserir(sessao);
        for (var invalid : List.of(
            new RefreshTokenPersistido(UUID.randomUUID(), sessao.id(), "c".repeat(64), dia(-1), dia(7), null, null),
            new RefreshTokenPersistido(UUID.randomUUID(), sessao.id(), "c".repeat(64), INICIO, dia(8), null, null),
            new RefreshTokenPersistido(UUID.randomUUID(), sessao.id(), "c".repeat(64), INICIO, dia(31), null, null),
            new RefreshTokenPersistido(UUID.randomUUID(), sessao.id(), "c".repeat(64), INICIO, INICIO, null, null),
            new RefreshTokenPersistido(UUID.randomUUID(), sessao.id(), "c".repeat(64), INICIO, dia(7), dia(-1), null),
            new RefreshTokenPersistido(UUID.randomUUID(), sessao.id(), "c".repeat(64), INICIO, dia(7), dia(7), null),
            new RefreshTokenPersistido(UUID.randomUUID(), sessao.id(), "c".repeat(64), INICIO, dia(7), null, dia(-1)))) {
            rejeita(() -> inserir(invalid), "23514");
        }
    }
    @Test void shouldSupportSlidingWindowWithoutMovingAbsoluteLimitOrErasingTokenHistory() {
        var sessao = sessao();inserir(sessao);
        var anterior = new RefreshTokenPersistido(UUID.randomUUID(), sessao.id(), "d".repeat(64), INICIO, dia(7), dia(6), null);inserir(anterior);
        jdbc.update("UPDATE sessoes SET renovado_em=?,expira_inatividade_em=? WHERE id=?", java.sql.Timestamp.from(dia(6)), java.sql.Timestamp.from(dia(13)), sessao.id());
        var posterior = new RefreshTokenPersistido(UUID.randomUUID(), sessao.id(), "e".repeat(64), dia(6), dia(13), null, null);inserir(posterior);
        assertThat(repository.historico(sessao.id())).containsExactly(anterior, posterior);
        rejeita(() -> jdbc.update("UPDATE sessoes SET expira_absoluta_em=? WHERE id=?", java.sql.Timestamp.from(dia(31)), sessao.id()), "23514");
        rejeita(() -> jdbc.update("UPDATE sessoes SET expira_inatividade_em=? WHERE id=?", java.sql.Timestamp.from(dia(12)), sessao.id()), "23514");
        rejeita(() -> jdbc.update("UPDATE sessoes SET renovado_em=? WHERE id=?", java.sql.Timestamp.from(dia(5)), sessao.id()), "23514");
        rejeita(() -> jdbc.update("UPDATE sessoes SET expira_inatividade_em=? WHERE id=?", java.sql.Timestamp.from(dia(31)), sessao.id()), "23514");
        jdbc.update("UPDATE sessoes SET renovado_em=?,expira_inatividade_em=? WHERE id=?", java.sql.Timestamp.from(dia(29)), java.sql.Timestamp.from(dia(30)), sessao.id());
        assertThat(repository.buscar(sessao.id()).orElseThrow().expiraInatividadeEm()).isEqualTo(dia(30));
        assertThat(repository.buscar(sessao.id()).orElseThrow().expiraAbsolutaEm()).isEqualTo(dia(30));
    }
    @Test void shouldPreserveConsumedAndRevokedStatesWithoutImplementingRevocationService() {
        var sessao = sessao();inserir(sessao);
        var token = new RefreshTokenPersistido(UUID.randomUUID(), sessao.id(), "f".repeat(64), INICIO, dia(7), dia(1), dia(2));inserir(token);
        assertThat(repository.historico(sessao.id())).containsExactly(token);
        rejeita(() -> jdbc.update("UPDATE refresh_tokens SET consumido_em=NULL WHERE id=?", token.id()), "23514");
        rejeita(() -> jdbc.update("UPDATE refresh_tokens SET revogado_em=NULL WHERE id=?", token.id()), "23514");
        rejeita(() -> jdbc.update("UPDATE refresh_tokens SET token_hash=? WHERE id=?", "a".repeat(64), token.id()), "23514");
        rejeita(() -> jdbc.update("UPDATE refresh_tokens SET expira_em=? WHERE id=?", java.sql.Timestamp.from(dia(6)), token.id()), "23514");
        jdbc.update("UPDATE sessoes SET revogado_em=?,motivo_revogacao='TESTE' WHERE id=?", java.sql.Timestamp.from(dia(3)), sessao.id());
        assertThat(repository.buscar(sessao.id()).orElseThrow().revogadoEm()).isEqualTo(dia(3));
        assertThat(repository.buscar(sessao.id()).orElseThrow().motivoRevogacao()).isEqualTo("TESTE");
        rejeita(() -> jdbc.update("UPDATE sessoes SET revogado_em=NULL,motivo_revogacao=NULL WHERE id=?", sessao.id()), "23514");
    }
    @Test void shouldParticipateInOneTransactionAndRollbackBothRecords() {
        var sessao = sessao();
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            repository.inserir(sessao);repository.inserir(token(sessao.id(), "1".repeat(64)));throw new IllegalStateException("FALHA_TESTE");
        })).hasMessage("FALHA_TESTE");
        assertThat(repository.buscar(sessao.id())).isEmpty();assertThat(repository.historico(sessao.id())).isEmpty();
    }
    @Test void shouldMigrateV10ToV11PreservingExistingAccountAndControl() throws Exception {
        var url = postgres.getJdbcUrl().replace("/sessoes_test", "/sessoes_evolution");
        try (var connection=dataSource.getConnection();var statement=connection.createStatement()) { statement.execute("CREATE DATABASE sessoes_evolution"); }
        try {
            Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).target("10").load().migrate();
            var person=UUID.randomUUID();var account=UUID.randomUUID();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword())) {
                try(var statement=connection.prepareStatement("INSERT INTO protecoes_pessoa(pessoa_id) VALUES (?)")) { statement.setObject(1,person);statement.executeUpdate(); }
                try(var statement=connection.prepareStatement("INSERT INTO contas(id,pessoa_id,email_corporativo,papel,situacao_cadastral,estado_ativacao,versao_observada,versao,criado_em,alterado_em) VALUES (?,?,'sessions@empresa.example.com','GERENTE','ATIVO','PENDENTE_ATIVACAO',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)")) {
                    statement.setObject(1,account);statement.setObject(2,person);assertThat(statement.executeUpdate()).isEqualTo(1);
                }
            }
            Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).target("11").load().migrate();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword());var statement=connection.prepareStatement("SELECT (SELECT count(*) FROM contas WHERE id=?)=1 AND (SELECT count(*) FROM controle_administrativo)=1 AND (SELECT count(*) FROM sessoes)=0 AND (SELECT count(*) FROM refresh_tokens)=0")) {
                statement.setObject(1,account);try(var rows=statement.executeQuery()) {assertThat(rows.next()).isTrue();assertThat(rows.getBoolean(1)).isTrue();}
            }
        } finally {try(var connection=dataSource.getConnection();var statement=connection.createStatement()){statement.execute("DROP DATABASE sessoes_evolution");}}
    }
}
