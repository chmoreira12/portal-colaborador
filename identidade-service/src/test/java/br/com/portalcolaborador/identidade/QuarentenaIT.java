package br.com.portalcolaborador.identidade;

import java.util.UUID;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import br.com.portalcolaborador.identidade.quarentena.*;
import br.com.portalcolaborador.identidade.conta.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest @ActiveProfiles("test") @Testcontainers
class QuarentenaIT {
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7").withDatabaseName("identidade_db").withUsername("identidade_user").withPassword(UUID.randomUUID().toString());
    @Autowired QuarentenaStore store;@Autowired JdbcTemplate jdbc;@Autowired ProtecaoPessoa protecao;
    @Autowired PlatformTransactionManager transactions;
    @Autowired br.com.portalcolaborador.identidade.recuperacao.RecuperacaoOperacional recovery;
    @Autowired br.com.portalcolaborador.identidade.provisionamento.ProvisionamentoContas service;
    @BeforeEach @AfterEach void cleanup() {
        jdbc.update("DELETE FROM auditoria_recuperacao");jdbc.update("DELETE FROM recuperacoes_kafka");jdbc.update("DELETE FROM particoes_suspensas");jdbc.update("DELETE FROM ocorrencias_kafka");
        jdbc.update("DELETE FROM quarentenas_pessoa");jdbc.update("DELETE FROM eventos_inbox");jdbc.update("DELETE FROM contas");
        jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("DELETE FROM protecoes_pessoa");
    }
    ConsumerRecord<String,String> record(UUID person,long offset) {
        return new ConsumerRecord<>(QuarentenaStore.TOPIC,0,offset,person.toString(),EventosTeste.evento(UUID.randomUUID(),person,"GERENTE","safe@empresa.example.com","ATIVO"));
    }
    @Test void shouldPersistQuarantineWithoutAccountAndDeduplicateTransport() {
        var pessoa=UUID.randomUUID();var r=record(pessoa,0);var occurrence=store.registrar(r,"CONTRATO_INVALIDO");
        assertThat(store.registrar(r,"CONTRATO_INVALIDO").id()).isEqualTo(occurrence.id());
        assertThat(store.aberta(pessoa)).isTrue();assertThat(protecao.possuiRestricoes(pessoa)).isTrue();
        assertThatThrownBy(()->service.processar(r.value())).isInstanceOf(br.com.portalcolaborador.identidade.inbox.IntegridadeEventoException.class);
        assertThat(occurrence.payload()).isEqualTo(r.value());assertThat(occurrence.dlt()).isEqualTo("PENDENTE");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM contas",Long.class)).isZero();
        assertThatThrownBy(()->store.registrar(record(pessoa,0),"CONTRATO_INVALIDO")).hasMessage("KAFKA_CONSUMO_INTERROMPIDO");
        assertThatThrownBy(()->jdbc.update("UPDATE ocorrencias_kafka SET payload='other' WHERE id=?",occurrence.id())).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        store.confirmarDlt(occurrence.id());assertThat(store.buscar(occurrence.id()).dlt()).isEqualTo("CONFIRMADA");
        store.confirmarDlt(occurrence.id());assertThat(jdbc.queryForObject("SELECT count(*) FROM ocorrencias_kafka",Long.class)).isEqualTo(1);
    }
    @Test void shouldRetainLaterEventsAndProtectIndependentRestrictions() {
        var person=UUID.randomUUID();protecao.restringir(person,UUID.randomUUID(),TipoRestricao.SEGURANCA,5);
        var initial=store.registrar(record(person,0),"PERSISTENCIA_FALHOU");store.confirmarDlt(initial.id());
        var later=record(person,1);var tx=new TransactionTemplate(transactions);
        assertThat(tx.<Boolean>execute(s->store.reterSeAberta(later))).isTrue();assertThat(tx.<Boolean>execute(s->store.reterSeAberta(later))).isTrue();
        assertThat(store.buscar(later.topic(),0,1).orElseThrow().dlt()).isEqualTo("NAO_EXIGIDA");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM restricoes_pessoa",Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM ocorrencias_kafka",Long.class)).isEqualTo(2);
        assertThatThrownBy(()->tx.execute(s->{store.registrar(record(person,2),"PERSISTENCIA_FALHOU");throw new IllegalStateException("rollback");})).hasMessage("rollback");
        assertThat(store.buscar(later.topic(),0,2)).isEmpty();
    }
    @Test void shouldPersistSuspensionAndNeverRetainArbitrarySecretFields() {
        var person=UUID.randomUUID();var r=record(person,0);var raw=r.value().replace("\"data\":","\"token\":\"private\",\"data\":");
        assertThat(MaterialEvento.preservar(raw)).isNull();
        var occurrence=store.registrar(new ConsumerRecord<>(r.topic(),0,0,r.key(),raw),"CONTRATO_INVALIDO");assertThat(occurrence.payload()).isNull();
        store.suspender(r.topic(),0,0,"MATERIAL_INSEGURO");store.suspender(r.topic(),0,3,"MATERIAL_INSEGURO");
        assertThat(store.suspensao(r.topic(),0)).contains(0L);
        assertThatThrownBy(()->MaterialEvento.pessoa(UUID.randomUUID().toString(),r.value())).hasMessage("KAFKA_CONSUMO_INTERROMPIDO");
    }

    private br.com.portalcolaborador.identidade.recuperacao.PedidoRecuperacao pedido() {
        return new br.com.portalcolaborador.identidade.recuperacao.PedidoRecuperacao(UUID.randomUUID(),"iam:operador",br.com.portalcolaborador.identidade.recuperacao.PedidoRecuperacao.Motivo.INFRAESTRUTURA_RESTAURADA);
    }
    @Test void shouldRecoverOriginalEventAndEquivalentPendingInOrderWithoutRemovingRestrictions() {
        var person=UUID.randomUUID();var original=record(person,0);var e=store.registrar(original,"PERSISTENCIA_FALHOU");store.confirmarDlt(e.id());
        var pending=new ConsumerRecord<>(original.topic(),0,1,original.key(),original.value());
        new TransactionTemplate(transactions).executeWithoutResult(status->assertThat(store.reterSeAberta(pending)).isTrue());
        protecao.restringir(person,UUID.randomUUID(),TipoRestricao.SEGURANCA,9);
        var operation=pedido();assertThat(recovery.pessoa(person,operation)).isEqualTo("CONCLUIDA");
        assertThat(recovery.pessoa(person,operation)).isEqualTo("CONCLUIDA");assertThat(store.aberta(person)).isFalse();
        assertThat(protecao.possuiRestricoes(person)).isTrue();assertThat(jdbc.queryForObject("SELECT count(*) FROM contas",Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox WHERE event_id=?",Long.class,e.eventId())).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM ocorrencias_kafka WHERE estado='PROCESSADO'",Long.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_recuperacao",Long.class)).isEqualTo(1);
    }
    @Test void shouldRejectIrreconcilableEventAndAuditWithoutPartialEffects() {
        var person=UUID.randomUUID();var r=record(person,0);var bad=r.value().replace("\"schemaVersion\":1","\"schemaVersion\":2");
        var e=store.registrar(new ConsumerRecord<>(r.topic(),0,0,r.key(),bad),"CONTRATO_INVALIDO");store.confirmarDlt(e.id());
        assertThat(recovery.pessoa(person,pedido())).isEqualTo("REJEITADA");assertThat(store.aberta(person)).isTrue();
        assertThat(store.buscar(e.id()).estado()).isEqualTo("PENDENTE");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox",Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM contas",Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_recuperacao WHERE resultado='REJEITADA'",Long.class)).isEqualTo(1);
    }
    @Test void shouldRollbackInterruptedRecoveryAndAllowNewAuthorizedAttempt() {
        var person=UUID.randomUUID();var r=record(person,0);var e=store.registrar(r,"PERSISTENCIA_FALHOU");store.confirmarDlt(e.id());
        jdbc.execute("ALTER TABLE contas ADD CONSTRAINT ck_recovery_fault CHECK(false)");
        try { assertThat(recovery.pessoa(person,pedido())).isEqualTo("REJEITADA"); }
        finally { jdbc.execute("ALTER TABLE contas DROP CONSTRAINT ck_recovery_fault"); }
        assertThat(store.aberta(person)).isTrue();assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox",Long.class)).isZero();
        assertThat(recovery.pessoa(person,pedido())).isEqualTo("CONCLUIDA");
    }

    @Test void shouldExecuteRestrictedOperationalProfileWithoutWebOrActiveListener() throws Exception {
        var person=UUID.randomUUID();var e=store.registrar(record(person,0),"PERSISTENCIA_FALHOU");store.confirmarDlt(e.id());
        var log=java.nio.file.Files.createTempFile("recuperacao-cli-",".log");Process process=null;
        try {
            var command=new ProcessBuilder(java.nio.file.Path.of(System.getProperty("java.home"),"bin","java").toString(),
                "-Xmx256m","-XX:MaxMetaspaceSize=192m","-XX:ActiveProcessorCount=2","-Djava.io.tmpdir="+System.getProperty("java.io.tmpdir"),
                "-jar",java.nio.file.Path.of("target/identidade-service-0.0.1-SNAPSHOT.jar").toAbsolutePath().toString(),"--spring.profiles.active=recuperacao","--alvo=pessoa","--pessoa-id="+person,
                "--operacao-id="+UUID.randomUUID(),"--responsavel=iam:operador","--motivo=INFRAESTRUTURA_RESTAURADA")
                .redirectErrorStream(true).redirectOutput(log.toFile());
            var env=command.environment();env.clear();env.put("LANG","C.UTF-8");env.put("TZ","UTC");env.put("SPRING_DATASOURCE_URL",postgres.getJdbcUrl());env.put("SPRING_DATASOURCE_USERNAME",postgres.getUsername());
            env.put("SPRING_DATASOURCE_PASSWORD",postgres.getPassword());env.put("KAFKA_BOOTSTRAP_SERVERS","127.0.0.1:1");
            process=command.start();assertThat(process.waitFor(60,java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            assertThat(process.exitValue()).isZero();assertThat(store.aberta(person)).isFalse();
            assertThat(java.nio.file.Files.readString(log)).contains("RECUPERACAO_KAFKA resultado=CONCLUIDA")
                .doesNotContain("Tomcat started","Kafka Consumer version","safe@empresa.example.com",postgres.getPassword());
        } finally {
            if(process!=null && process.isAlive()) { process.destroy();if(!process.waitFor(10,java.util.concurrent.TimeUnit.SECONDS)) { process.destroyForcibly();assertThat(process.waitFor(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue(); } }
            java.nio.file.Files.deleteIfExists(log);
        }
    }
}
