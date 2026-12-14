package br.com.portalcolaborador.identidade;

import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import br.com.portalcolaborador.identidade.continuidade.*;
import br.com.portalcolaborador.identidade.conta.*;
import br.com.portalcolaborador.identidade.convite.*;
import br.com.portalcolaborador.identidade.provisionamento.ProvisionamentoContas;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest @ActiveProfiles("test") @Testcontainers
class ContinuidadeIT {
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7")
        .withDatabaseName("continuidade").withUsername("teste").withPassword(UUID.randomUUID().toString());
    @Autowired JdbcTemplate jdbc; @Autowired GerentesAptos aptos; @Autowired ControleAdministrativo controle;
    @Autowired ContinuidadeAdministrativa continuidade; @Autowired ProtecaoPessoa protecao;
    @Autowired ProvisionamentoContas provisionamento; @Autowired AtivacaoContas ativacao;
    @Autowired CriptografiaConvites crypto; @Autowired javax.sql.DataSource dataSource;
    @AfterEach void limpar() {
        jdbc.update("DELETE FROM auditoria_continuidade");jdbc.update("DELETE FROM ocorrencias_kafka");jdbc.update("DELETE FROM quarentenas_pessoa");
        jdbc.update("DELETE FROM eventos_inbox");jdbc.update("DELETE FROM contas");jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("DELETE FROM protecoes_pessoa");jdbc.update("DELETE FROM auditoria_ativacao");
    }
    private UUID cadastrar(String papel,String situacao,boolean ativar) {
        var pessoa=UUID.randomUUID();provisionamento.processar(EventosTeste.evento(UUID.randomUUID(),pessoa,papel,pessoa+"@empresa.example.com",situacao));
        if(ativar) { ativar(pessoa); } return pessoa;
    }
    private void ativar(UUID pessoa) {
        var token=jdbc.queryForObject("SELECT n.* FROM notificacoes_convite n JOIN contas c ON c.id=n.conta_id WHERE c.pessoa_id=?",(rs,row)->crypto.decifrar(new CriptografiaConvites.Material(rs.getBytes("cifra"),rs.getBytes("nonce"),rs.getString("versao_chave")),rs.getObject("id",UUID.class),rs.getObject("conta_id",UUID.class),rs.getObject("token_id",UUID.class)),pessoa);
        ativacao.ativar(token,"Uma frase sintética muito segura 974!".toCharArray());
    }
    @Test void shouldRequireOrganizationTransactionAndCountOnlyActuallyEligibleManagers() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM controle_administrativo WHERE id=1",Long.class)).isEqualTo(1);
        assertThatThrownBy(controle::bloquear).isInstanceOf(org.springframework.transaction.IllegalTransactionStateException.class);
        cadastrar("GERENTE","ATIVO",false);cadastrar("GERENTE","INATIVO",false);cadastrar("COLABORADOR","ATIVO",true);
        assertThat(aptos.quantidade()).isZero();var apto=cadastrar("GERENTE","ATIVO",true);
        assertThat(aptos.quantidade()).isEqualTo(1);assertThat(aptos.pessoa(apto)).isTrue();
        assertThat(jdbc.queryForObject("SELECT versao_seguranca_efetivada=0 AND versao_observada=1 FROM contas WHERE pessoa_id=?",Boolean.class,apto)).isTrue();
        // Snapshot cadastral inativo deve excluir mesmo com ativação e credencial válidas.
        jdbc.update("UPDATE contas SET situacao_cadastral='INATIVO' WHERE pessoa_id=?",apto);
        assertThat(aptos.pessoa(apto)).isFalse();assertThat(aptos.quantidade()).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM credenciais cr JOIN contas c ON c.id=cr.conta_id WHERE c.pessoa_id=?",Long.class,apto)).isEqualTo(1);

    }
    @Test void shouldGuardLastManagerAndAllowRestrictionWithAnotherEligibleManager() {
        var first=cadastrar("GERENTE","ATIVO",true);
        assertThatThrownBy(()->continuidade.restringirAdministrativamente(first,UUID.randomUUID(),TipoRestricao.CADASTRAL,1)).isInstanceOf(UltimoGerenteAptoException.class);
        assertThat(aptos.pessoa(first)).isTrue();assertThat(jdbc.queryForObject("SELECT count(*) FROM restricoes_pessoa",Long.class)).isZero();
        var second=cadastrar("GERENTE","ATIVO",true);var restriction=UUID.randomUUID();
        continuidade.restringirAdministrativamente(first,restriction,TipoRestricao.CADASTRAL,1);
        continuidade.restringirAdministrativamente(first,restriction,TipoRestricao.CADASTRAL,1);
        assertThat(aptos.quantidade()).isEqualTo(1);assertThat(aptos.pessoa(second)).isTrue();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_continuidade",Long.class)).isEqualTo(1);
    }
    @Test void shouldPermitTechnicalContainmentAndPreservePreProvisioningRestrictions() {
        var first=cadastrar("GERENTE","ATIVO",true);protecao.restringir(first,UUID.randomUUID(),TipoRestricao.SEGURANCA,1);
        assertThat(aptos.quantidade()).isZero();
        var pessoa=UUID.randomUUID();protecao.restringir(pessoa,UUID.randomUUID(),TipoRestricao.SEGURANCA,2);
        provisionamento.processar(EventosTeste.evento(UUID.randomUUID(),pessoa,"GERENTE",pessoa+"@empresa.example.com","ATIVO"));
        assertThat(protecao.possuiRestricoes(pessoa)).isTrue();assertThat(aptos.pessoa(pessoa)).isFalse();
    }
    @Test void shouldRollbackAdministrativeRestrictionIfAuditFails() {
        var first=cadastrar("GERENTE","ATIVO",true);cadastrar("GERENTE","ATIVO",true);
        jdbc.execute("ALTER TABLE auditoria_continuidade ADD CONSTRAINT ck_it_audit CHECK(resultado<>'RESTRICAO_APLICADA')");
        try { assertThatThrownBy(()->continuidade.restringirAdministrativamente(first,UUID.randomUUID(),TipoRestricao.CADASTRAL,1)).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class); }
        finally {jdbc.execute("ALTER TABLE auditoria_continuidade DROP CONSTRAINT ck_it_audit");}
        assertThat(aptos.quantidade()).isEqualTo(2);assertThat(protecao.possuiRestricoes(first)).isFalse();
    }
    @Test void shouldSerializeConcurrentRestrictionsAndPreserveOneManager() throws Exception {
        var first=cadastrar("GERENTE","ATIVO",true);var second=cadastrar("GERENTE","ATIVO",true);
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);var start=new java.util.concurrent.CountDownLatch(1);
        try(var owner=dataSource.getConnection()) {
            owner.setAutoCommit(false);try(var lock=owner.prepareStatement("SELECT id FROM controle_administrativo WHERE id=1 FOR UPDATE")){try(var rows=lock.executeQuery()){assertThat(rows.next()).isTrue();}}
            var futures=new ArrayList<java.util.concurrent.Future<String>>();
            for(var pessoa:List.of(first,second)) {futures.add(pool.submit(()->{if(!start.await(5,java.util.concurrent.TimeUnit.SECONDS)){throw new IllegalStateException("LATCH_TIMEOUT");}try{continuidade.restringirAdministrativamente(pessoa,UUID.randomUUID(),TipoRestricao.CADASTRAL,1);return "APLICADA";}catch(UltimoGerenteAptoException ex){return ex.getMessage();}}));}
            start.countDown();
            org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(7)).until(()->jdbc.queryForObject("SELECT count(*) FROM pg_stat_activity WHERE wait_event_type='Lock' AND query LIKE 'SELECT id FROM controle_administrativo%'",Long.class)==2);
            owner.commit();var results=new ArrayList<String>();for(var f:futures){results.add(f.get(15,java.util.concurrent.TimeUnit.SECONDS));}
            assertThat(results).containsExactlyInAnyOrder("APLICADA","ULTIMO_GERENTE_APTO");
        } finally {pool.shutdownNow();assertThat(pool.awaitTermination(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue();}
        assertThat(aptos.quantidade()).isEqualTo(1);assertThat(jdbc.queryForObject("SELECT count(*) FROM restricoes_pessoa",Long.class)).isEqualTo(1);
    }
    @Test void shouldExcludeUnresolvedQuarantineAndNotRemoveIndependentRestrictions() {
        var pessoa=cadastrar("GERENTE","ATIVO",true);
        jdbc.update("INSERT INTO quarentenas_pessoa(pessoa_id,estado) VALUES (?,'ABERTA')",pessoa);
        assertThat(aptos.pessoa(pessoa)).isFalse();
        jdbc.update("UPDATE quarentenas_pessoa SET estado='RECUPERANDO' WHERE pessoa_id=?",pessoa);
        assertThat(aptos.quantidade()).isZero();
        protecao.restringir(pessoa,UUID.randomUUID(),TipoRestricao.SEGURANCA,2);
        jdbc.update("UPDATE quarentenas_pessoa SET estado='RESOLVIDA',encerrada_em=statement_timestamp() WHERE pessoa_id=?",pessoa);
        assertThat(aptos.pessoa(pessoa)).isFalse();
    }
    @Test void shouldSerializeActivationWithControlledRestrictionWithoutLockInversion() throws Exception {
        var first=cadastrar("GERENTE","ATIVO",true);var pending=cadastrar("GERENTE","ATIVO",false);
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);var start=new java.util.concurrent.CountDownLatch(1);
        try(var owner=dataSource.getConnection()) {
            owner.setAutoCommit(false);try(var lock=owner.prepareStatement("SELECT id FROM controle_administrativo WHERE id=1 FOR UPDATE")){try(var rows=lock.executeQuery()){assertThat(rows.next()).isTrue();}}
            var activation=pool.submit(()->{if(!start.await(5,java.util.concurrent.TimeUnit.SECONDS)){throw new IllegalStateException("LATCH_TIMEOUT");}ativar(pending);return "ATIVA";});
            var restriction=pool.submit(()->{if(!start.await(5,java.util.concurrent.TimeUnit.SECONDS)){throw new IllegalStateException("LATCH_TIMEOUT");}try{continuidade.restringirAdministrativamente(first,UUID.randomUUID(),TipoRestricao.CADASTRAL,1);return "APLICADA";}catch(UltimoGerenteAptoException ex){return ex.getMessage();}});
            start.countDown();
            org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(10)).until(()->jdbc.queryForObject("SELECT count(*) FROM pg_stat_activity WHERE wait_event_type='Lock' AND query LIKE 'SELECT id FROM controle_administrativo%'",Long.class)==2);
            owner.commit();assertThat(activation.get(15,java.util.concurrent.TimeUnit.SECONDS)).isEqualTo("ATIVA");
            assertThat(restriction.get(15,java.util.concurrent.TimeUnit.SECONDS)).isIn("APLICADA","ULTIMO_GERENTE_APTO");
        } finally {pool.shutdownNow();assertThat(pool.awaitTermination(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue();}
        assertThat(aptos.pessoa(pending)).isTrue();assertThat(aptos.quantidade()).isBetween(1L,2L);
    }

    @Test void shouldMigrateV9ToV10PreservingExistingAccount() throws Exception {
        var url=postgres.getJdbcUrl().replace("/continuidade","/continuity_evolution");
        try(var admin=dataSource.getConnection();var statement=admin.createStatement()){statement.execute("CREATE DATABASE continuity_evolution");}
        try {
            org.flywaydb.core.Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).target("9").load().migrate();
            var person=UUID.randomUUID();var account=UUID.randomUUID();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword())) {
                try(var anchor=connection.prepareStatement("INSERT INTO protecoes_pessoa(pessoa_id) VALUES (?)")){anchor.setObject(1,person);anchor.executeUpdate();}
                try(var statement=connection.prepareStatement("INSERT INTO contas(id,pessoa_id,email_corporativo,papel,situacao_cadastral,estado_ativacao,versao_observada,versao,criado_em,alterado_em) VALUES (?,?,'legacy@empresa.example.com','GERENTE','ATIVO','PENDENTE_ATIVACAO',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)")){statement.setObject(1,account);statement.setObject(2,person);assertThat(statement.executeUpdate()).isEqualTo(1);}
            }
            org.flywaydb.core.Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).load().migrate();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword());var statement=connection.prepareStatement("SELECT (SELECT count(*) FROM contas WHERE id=?)=1 AND (SELECT count(*) FROM controle_administrativo)=1")) {
                statement.setObject(1,account);try(var rows=statement.executeQuery()){assertThat(rows.next()).isTrue();assertThat(rows.getBoolean(1)).isTrue();}
            }
        } finally {try(var admin=dataSource.getConnection();var statement=admin.createStatement()){statement.execute("DROP DATABASE continuity_evolution");}}
    }

}
