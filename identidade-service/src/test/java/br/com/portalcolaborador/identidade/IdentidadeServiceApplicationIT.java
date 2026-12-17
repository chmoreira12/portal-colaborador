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
    @Container @ServiceConnection static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.7")
            .withDatabaseName("identidade_db").withUsername("identidade_user").withPassword(java.util.UUID.randomUUID().toString());
    @Autowired DataSource dataSource;
    @Autowired Flyway flyway;
    @Autowired Environment env;
    @Autowired MockMvc mvc;
    @Test void shouldStartWithIndependentPostgresAndUtcSession() throws Exception {
        try(var connection=dataSource.getConnection();var statement=connection.createStatement();var rs=statement.executeQuery("SHOW TIME ZONE")) {
            assertThat(rs.next()).isTrue();assertThat(rs.getString(1)).isEqualTo("UTC");
        }
        assertThat(flyway.getConfiguration().isCleanDisabled()).isTrue();
        assertThat(java.util.Arrays.stream(flyway.info().applied()).filter(info->info.getVersion()!=null)
                .map(info->info.getVersion().getVersion()).toList()).containsExactly("1","2","3","4","5","6","7","8","9","10","11","12","13","14","15");
        assertThat(flyway.getConfiguration().isBaselineOnMigrate()).isFalse();
        var pool=(com.zaxxer.hikari.HikariDataSource)dataSource;
        assertThat(pool.getPoolName()).isEqualTo("identidade-pool");assertThat(pool.getMaximumPoolSize()).isEqualTo(5);
        assertThat(pool.getMinimumIdle()).isEqualTo(2);assertThat(pool.getConnectionTimeout()).isEqualTo(3000);
        assertThat(pool.getConnectionInitSql()).isEqualTo("SET TIME ZONE 'UTC'");
        assertThat(env.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(env.getProperty("spring.jpa.open-in-view",Boolean.class)).isFalse();
    }
    @Test void shouldExposeOnlyNativeHealthWithoutSensitiveDetails() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.details").doesNotExist()).andExpect(jsonPath("$.components").doesNotExist());
        for(var probe:java.util.List.of("liveness","readiness")) {
            mvc.perform(get("/actuator/health/"+probe)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"))
                    .andExpect(jsonPath("$.details").doesNotExist()).andExpect(jsonPath("$.components").doesNotExist());
        }
        for(var path:java.util.List.of("/actuator","/actuator/env","/actuator/beans","/actuator/metrics","/actuator/loggers",
                "/actuator/mappings","/actuator/info","/v3/api-docs","/swagger-ui/index.html","/api/v1/contas")) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
        assertThat(env.getProperty("management.endpoints.jmx.exposure.exclude")).isEqualTo("*");
    }

    @org.junit.jupiter.api.Nested
    class Provisionamento {
        @Autowired br.com.portalcolaborador.identidade.provisionamento.ProvisionamentoContas service;
        @Autowired br.com.portalcolaborador.identidade.conta.ContaRepository contas;
        @Autowired br.com.portalcolaborador.identidade.conta.ProtecaoPessoa protecao;
        @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
        @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;
        @org.junit.jupiter.api.BeforeEach @org.junit.jupiter.api.AfterEach void limpar() {
            jdbc.update("DELETE FROM eventos_inbox");jdbc.update("DELETE FROM restricoes_pessoa");
            jdbc.update("DELETE FROM contas");jdbc.update("DELETE FROM protecoes_pessoa");
        }
        @Test void shouldPersistOneInvitationAtomicallyAndRollbackRealQueueFailure() {
            var person=java.util.UUID.randomUUID();var payload=EventosTeste.evento(java.util.UUID.randomUUID(),person,"GERENTE","atomic-invite@empresa.example.com","ATIVO");
            jdbc.execute("ALTER TABLE notificacoes_convite ADD CONSTRAINT ck_it_convite CHECK (tentativas<0)");
            try { assertThatThrownBy(()->service.processar(payload)).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class); }
            finally { jdbc.execute("ALTER TABLE notificacoes_convite DROP CONSTRAINT ck_it_convite"); }
            assertThat(contas.findByPessoaId(person)).isEmpty();assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox WHERE pessoa_id=?",Long.class,person)).isZero();
            service.processar(payload);service.processar(payload);var account=contas.findByPessoaId(person).orElseThrow();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM tokens_ativacao WHERE conta_id=?",Long.class,account.getId())).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM notificacoes_convite WHERE conta_id=? AND octet_length(cifra)=59 AND octet_length(nonce)=12",Long.class,account.getId())).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT EXTRACT(EPOCH FROM expira_em-criado_em)::bigint FROM tokens_ativacao WHERE conta_id=?",Long.class,account.getId())).isEqualTo(86400);
        }
        @Test void shouldNotInviteInactiveOrIndependentlyRestrictedAccounts() {
            var inactive=java.util.UUID.randomUUID();service.processar(EventosTeste.evento(java.util.UUID.randomUUID(),inactive,"GERENTE","inactive-invite@empresa.example.com","INATIVO"));
            var restricted=java.util.UUID.randomUUID();protecao.restringir(restricted,java.util.UUID.randomUUID(),br.com.portalcolaborador.identidade.conta.TipoRestricao.SEGURANCA,8);
            service.processar(EventosTeste.evento(java.util.UUID.randomUUID(),restricted,"GERENTE","restricted-invite@empresa.example.com","ATIVO"));
            assertThat(jdbc.queryForObject("SELECT count(*) FROM notificacoes_convite",Long.class)).isZero();
        }
        @Test void shouldEnforceSingleActiveTokenAndCredentialStateAtCommit() {
            var person=java.util.UUID.randomUUID();service.processar(EventosTeste.evento(java.util.UUID.randomUUID(),person,"GERENTE","tokens@empresa.example.com","ATIVO"));
            var account=contas.findByPessoaId(person).orElseThrow();var tokens=new br.com.portalcolaborador.identidade.convite.Tokens();
            jdbc.update("UPDATE tokens_ativacao SET estado='REVOGADO',encerrado_em=CURRENT_TIMESTAMP WHERE conta_id=?",account.getId());
            String sql="INSERT INTO tokens_ativacao(id,conta_id,finalidade,token_hash,estado,criado_em,expira_em) VALUES (?,?,'ATIVACAO',?,'ATIVO',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP+interval '24 hours')";
            jdbc.update(sql,java.util.UUID.randomUUID(),account.getId(),tokens.gerar().hash());
            assertThatThrownBy(()->jdbc.update(sql,java.util.UUID.randomUUID(),account.getId(),tokens.gerar().hash())).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
            jdbc.update("UPDATE tokens_ativacao SET estado='REVOGADO',encerrado_em=CURRENT_TIMESTAMP WHERE conta_id=?",account.getId());
            assertThat(jdbc.update(sql,java.util.UUID.randomUUID(),account.getId(),tokens.gerar().hash())).isEqualTo(1);
            assertThatThrownBy(()->jdbc.update("UPDATE contas SET estado_ativacao='ATIVA' WHERE id=?",account.getId())).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM credenciais WHERE conta_id=?",Long.class,account.getId())).isZero();
            assertThat(contas.findById(account.getId()).orElseThrow().getEstadoAtivacao()).isEqualTo(br.com.portalcolaborador.identidade.conta.EstadoAtivacao.PENDENTE_ATIVACAO);
        }
        @Test void shouldProvisionBothRolesWithPendingActivationAndSeparateVersions() {
            for(var role:br.com.portalcolaborador.identidade.conta.Papel.values()) {
                var pessoa=java.util.UUID.randomUUID();var payload=EventosTeste.evento(java.util.UUID.randomUUID(),pessoa,role.name(),role.name().toLowerCase()+"@empresa.example.com","ATIVO");
                var result=service.processar(payload);assertThat(result.duplicado()).isFalse();
                var account=contas.findByPessoaId(pessoa).orElseThrow();assertThat(account.getId().version()).isEqualTo(4);
                assertThat(account.getEstadoAtivacao()).isEqualTo(br.com.portalcolaborador.identidade.conta.EstadoAtivacao.PENDENTE_ATIVACAO);
                assertThat(account.getPapel()).isEqualTo(role);assertThat(account.getVersaoObservada()).isEqualTo(1);
                assertThat(account.getVersaoSegurancaEfetivada()).isZero();assertThat(account.getVersao()).isZero();
            }
        }
        @Test void shouldPreserveRestrictionBeforeAccountAndInactiveSnapshot() {
            var pessoa=java.util.UUID.randomUUID();var restriction=java.util.UUID.randomUUID();
            protecao.restringir(pessoa,restriction,br.com.portalcolaborador.identidade.conta.TipoRestricao.SEGURANCA,7);
            var payload=EventosTeste.evento(java.util.UUID.randomUUID(),pessoa,"GERENTE","blocked@empresa.example.com","ATIVO");
            assertThat(service.processar(payload).elegivelParaIniciarAtivacao()).isFalse();
            assertThat(protecao.possuiRestricoes(pessoa)).isTrue();
            assertThat(jdbc.queryForObject("SELECT versao_fence FROM restricoes_pessoa WHERE id=?",Long.class,restriction)).isEqualTo(7);
            var inactive=EventosTeste.evento(java.util.UUID.randomUUID(),java.util.UUID.randomUUID(),"COLABORADOR","inactive@empresa.example.com","INATIVO");
            assertThat(service.processar(inactive).elegivelParaIniciarAtivacao()).isFalse();
        }
        @Test void shouldDeduplicateCompatibleExtrasAndRejectDivergentEventOrLogicalIdentity() {
            var id=java.util.UUID.randomUUID();var pessoa=java.util.UUID.randomUUID();
            var payload=EventosTeste.evento(id,pessoa,"GERENTE","first@empresa.example.com","ATIVO");service.processar(payload);
            var json=tools.jackson.databind.json.JsonMapper.builder().build();var extra=(tools.jackson.databind.node.ObjectNode)json.readTree(payload);
            extra.put("futureOptional",true);((tools.jackson.databind.node.ObjectNode)extra.get("data")).put("futureOptional",true);
            assertThat(service.processar(extra.toString()).duplicado()).isTrue();
            assertThatThrownBy(()->service.processar(payload.replace("first@","second@"))).isInstanceOf(br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException.class);
            assertThatThrownBy(()->service.processar(payload.replace(id.toString(),java.util.UUID.randomUUID().toString()))).isInstanceOf(br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException.class);
            assertThatThrownBy(()->service.processar(payload.replace("GERENTE","COLABORADOR"))).isInstanceOf(br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException.class);
            assertThat(contas.findByPessoaId(pessoa).orElseThrow().getEmailCorporativo()).isEqualTo("first@empresa.example.com");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM contas",Long.class)).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox",Long.class)).isEqualTo(1);
        }
        @Test void shouldRollbackInboxAndAccountOnRealConstraintFailureThenAllowRetry() {
            var id=java.util.UUID.randomUUID();var pessoa=java.util.UUID.randomUUID();var payload=EventosTeste.evento(id,pessoa,"GERENTE","fault@empresa.example.com","ATIVO");
            jdbc.execute("ALTER TABLE contas ADD CONSTRAINT ck_it_fault CHECK(email_corporativo <> 'fault@empresa.example.com')");
            try { assertThatThrownBy(()->service.processar(payload)).isInstanceOf(RuntimeException.class); }
            finally { jdbc.execute("ALTER TABLE contas DROP CONSTRAINT ck_it_fault"); }
            assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox",Long.class)).isZero();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM contas",Long.class)).isZero();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM protecoes_pessoa",Long.class)).isZero();
            assertThat(service.processar(payload).duplicado()).isFalse();
        }
        @Test void shouldRejectDuplicateEmailAcrossPeopleAndNeverOverwriteNewerSnapshot() {
            var pessoa=java.util.UUID.randomUUID();var payload=EventosTeste.evento(java.util.UUID.randomUUID(),pessoa,"GERENTE","same@empresa.example.com","ATIVO");service.processar(payload);
            assertThatThrownBy(()->service.processar(EventosTeste.evento(java.util.UUID.randomUUID(),java.util.UUID.randomUUID(),"COLABORADOR","same@empresa.example.com","ATIVO"))).isInstanceOf(RuntimeException.class);
            jdbc.update("UPDATE contas SET versao_observada=2,versao_seguranca_efetivada=2,email_corporativo='new@empresa.example.com',situacao_cadastral='INATIVO' WHERE pessoa_id=?",pessoa);
            assertThat(service.processar(payload).duplicado()).isTrue();
            assertThat(contas.findByPessoaId(pessoa).orElseThrow().getEmailCorporativo()).isEqualTo("new@empresa.example.com");
            assertThat(contas.findByPessoaId(pessoa).orElseThrow().getVersaoSegurancaEfetivada()).isEqualTo(2);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox",Long.class)).isEqualTo(1);
        }

        @Test void shouldSerializeConcurrentDeliveriesWithoutDuplicateAccountOrInbox() throws Exception {
            var pessoa=java.util.UUID.randomUUID();var payload=EventosTeste.evento(java.util.UUID.randomUUID(),pessoa,"GERENTE","race@empresa.example.com","ATIVO");
            var barrier=new java.util.concurrent.CyclicBarrier(2);var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
            try {
                var first=pool.submit(()->{barrier.await(10,java.util.concurrent.TimeUnit.SECONDS);return service.processar(payload);});
                var second=pool.submit(()->{barrier.await(10,java.util.concurrent.TimeUnit.SECONDS);return service.processar(payload);});
                var results=java.util.List.of(first.get(15,java.util.concurrent.TimeUnit.SECONDS),second.get(15,java.util.concurrent.TimeUnit.SECONDS));
                assertThat(results.stream().filter(r->r.duplicado()).count()).isEqualTo(1);
                assertThat(jdbc.queryForObject("SELECT count(*) FROM contas",Long.class)).isEqualTo(1);
                assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox",Long.class)).isEqualTo(1);
            } finally { pool.shutdownNow();assertThat(pool.awaitTermination(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue(); }
        }
        @Test void shouldRejectMalformedFutureOrMismatchedKeyWithoutPersistingAnything() {
            var pessoa=java.util.UUID.randomUUID();var payload=EventosTeste.evento(java.util.UUID.randomUUID(),pessoa,"GERENTE","invalid@empresa.example.com","ATIVO");
            for(var invalid:java.util.List.of("{invalid",payload.replace("\"aggregateVersion\":1","\"aggregateVersion\":2"),payload.replace("\"schemaVersion\":1","\"schemaVersion\":2"))) {
                assertThatThrownBy(()->service.processar(invalid)).isInstanceOf(br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException.class);
            }
            for(var key:java.util.List.of("not-a-uuid",java.util.UUID.randomUUID().toString())) {
                assertThatThrownBy(()->service.processarKafka(key,payload)).isInstanceOf(br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException.class);
            }
            assertThatThrownBy(()->service.processarKafka(null,payload)).isInstanceOf(br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException.class);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox",Long.class)).isZero();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM contas",Long.class)).isZero();
        }
        @Test void shouldBlockOnPreProvisioningAnchorAndPreserveRestriction() throws Exception {
            var pessoa=java.util.UUID.randomUUID();var barrier=new java.util.concurrent.CountDownLatch(1);var release=new java.util.concurrent.CountDownLatch(1);
            var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
            try {
                var holder=pool.submit(()->new org.springframework.transaction.support.TransactionTemplate(transactionManager).execute(status->{
                    protecao.bloquear(pessoa);protecao.restringir(pessoa,java.util.UUID.randomUUID(),br.com.portalcolaborador.identidade.conta.TipoRestricao.CADASTRAL,3);
                    barrier.countDown();
                    try { if(!release.await(8,java.util.concurrent.TimeUnit.SECONDS)) { throw new IllegalStateException("Timeout de teste."); } }
                    catch(InterruptedException ex) { Thread.currentThread().interrupt();throw new IllegalStateException("Teste interrompido."); }
                    return true;
                }));
                assertThat(barrier.await(5,java.util.concurrent.TimeUnit.SECONDS)).isTrue();
                var future=pool.submit(()->service.processar(EventosTeste.evento(java.util.UUID.randomUUID(),pessoa,"GERENTE","blocked.race@empresa.example.com","ATIVO")));
                org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(5)).untilAsserted(()->assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM pg_stat_activity WHERE wait_event_type='Lock' AND query LIKE '%protecoes_pessoa%'",Long.class)).isPositive());
                release.countDown();assertThat(holder.get(12,java.util.concurrent.TimeUnit.SECONDS)).isTrue();
                assertThat(future.get(12,java.util.concurrent.TimeUnit.SECONDS).elegivelParaIniciarAtivacao()).isFalse();
                assertThat(protecao.possuiRestricoes(pessoa)).isTrue();
            } finally { release.countDown();pool.shutdownNow();assertThat(pool.awaitTermination(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue(); }
        }
    }
}
