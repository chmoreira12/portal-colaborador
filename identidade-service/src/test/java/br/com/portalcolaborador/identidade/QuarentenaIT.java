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
    @Autowired br.com.portalcolaborador.identidade.jwt.PoliticaTokens politicaTokens;
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7").withDatabaseName("identidade_db").withUsername("identidade_user").withPassword(UUID.randomUUID().toString());
    @Autowired QuarentenaStore store;@Autowired JdbcTemplate jdbc;@Autowired ProtecaoPessoa protecao;
    @Autowired PlatformTransactionManager transactions;
    @Autowired br.com.portalcolaborador.identidade.recuperacao.RecuperacaoOperacional recovery;
    @Autowired br.com.portalcolaborador.identidade.kafka.FluxoCadastroKafka consumo;
    @Autowired br.com.portalcolaborador.identidade.provisionamento.ProvisionamentoContas service;
    @BeforeEach @AfterEach void cleanup() {
        jdbc.update("DELETE FROM auditoria_recuperacao");jdbc.update("DELETE FROM recuperacoes_kafka");jdbc.update("DELETE FROM incidentes_particao");jdbc.update("DELETE FROM particoes_suspensas");jdbc.update("DELETE FROM ocorrencias_kafka");
        jdbc.update("DELETE FROM quarentenas_pessoa");jdbc.update("DELETE FROM eventos_inbox");jdbc.update("DELETE FROM contas");
        jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("DELETE FROM protecoes_pessoa");
    }
    ConsumerRecord<String,String> record(UUID person,long offset) {
        return new ConsumerRecord<>(QuarentenaStore.TOPIC,0,offset,person.toString(),EventosTeste.evento(UUID.randomUUID(),person,"GERENTE","safe@empresa.example.com","ATIVO"));
    }
    @Test void shouldPersistQuarantineWithoutAccountAndDeduplicateTransport() {
        var pessoa=UUID.randomUUID();var r=record(pessoa,0);var occurrence=store.registrar(r,"CONTRATO_INVALIDO");
        assertThat(store.registrar(r,"CONTRATO_INVALIDO").id()).isEqualTo(occurrence.id());
        assertThatNoException().isThrownBy(()->store.conferirRetomada(r));
        assertThatThrownBy(()->store.conferirRetomada(record(pessoa,0))).hasMessage("KAFKA_CONSUMO_INTERROMPIDO");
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
        assertThatThrownBy(()->store.conferirRetomada(new ConsumerRecord<>(r.topic(),0,0,r.key(),raw))).hasMessage("KAFKA_CONSUMO_INTERROMPIDO");
        store.suspender(r.topic(),0,0,"MATERIAL_INSEGURO");store.suspender(r.topic(),0,3,"MATERIAL_INSEGURO");
        assertThat(store.suspensao(r.topic(),0)).contains(0L);
        jdbc.update("UPDATE particoes_suspensas SET estado='LIBERADA',liberada_em=statement_timestamp() WHERE particao=0");
        store.suspender(r.topic(),0,7,"MATERIAL_INSEGURO");assertThat(store.suspensao(r.topic(),0)).contains(7L);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM incidentes_particao",Long.class)).isEqualTo(3);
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
        assertThat(jdbc.queryForObject("SELECT resultado FROM recuperacoes_kafka",String.class)).isEqualTo("REJEITADA_CONTRATO_INVALIDO");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox",Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM contas",Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_recuperacao WHERE resultado LIKE 'REJEITADA%'",Long.class)).isEqualTo(1);
    }
    @Test void shouldRollbackInterruptedRecoveryAndAllowNewAuthorizedAttempt() {
        var person=UUID.randomUUID();var r=record(person,0);var e=store.registrar(r,"PERSISTENCIA_FALHOU");store.confirmarDlt(e.id());
        jdbc.execute("ALTER TABLE contas ADD CONSTRAINT ck_recovery_fault CHECK(false)");
        try { assertThat(recovery.pessoa(person,pedido())).isEqualTo("REJEITADA"); }
        finally { jdbc.execute("ALTER TABLE contas DROP CONSTRAINT ck_recovery_fault"); }
        assertThat(store.aberta(person)).isTrue();assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox",Long.class)).isZero();
        assertThat(recovery.pessoa(person,pedido())).isEqualTo("CONCLUIDA");
    }

    private Process iniciarCli(UUID person,UUID operation,java.nio.file.Path log) throws java.io.IOException {
        var command=new ProcessBuilder(java.nio.file.Path.of(System.getProperty("java.home"),"bin","java").toString(),
            "-Xmx256m","-XX:MaxMetaspaceSize=192m","-XX:ActiveProcessorCount=2","-Djava.io.tmpdir="+System.getProperty("java.io.tmpdir"),
            "-jar",java.nio.file.Path.of("target/identidade-service-0.0.1-SNAPSHOT.jar").toAbsolutePath().toString(),"--spring.profiles.active=recuperacao","--alvo=pessoa","--pessoa-id="+person,
            "--operacao-id="+operation,"--responsavel=iam:operador","--motivo=INFRAESTRUTURA_RESTAURADA")
            .redirectErrorStream(true).redirectOutput(log.toFile());
        var env=command.environment();env.clear();env.put("LANG","C.UTF-8");env.put("TZ","UTC");env.put("SPRING_DATASOURCE_URL",postgres.getJdbcUrl());env.put("SPRING_DATASOURCE_USERNAME",postgres.getUsername());
        env.put("PORTAL_CONVITES_CHAVE",br.com.portalcolaborador.identidade.convite.ConfiguracaoTesteConvites.CHAVE);
        env.put("PORTAL_CONVITES_VERSAOCHAVE","teste");env.put("PORTAL_CONVITES_ORIGEM","https://portal.example.com");env.put("PORTAL_CONVITES_REMETENTE","portal@example.com");
        env.put("SMTP_HOST","127.0.0.1");env.put("SMTP_USERNAME","operacional-teste");env.put("SMTP_PASSWORD",UUID.randomUUID().toString());
        env.put("SPRING_DATASOURCE_PASSWORD",postgres.getPassword());env.put("KAFKA_BOOTSTRAP_SERVERS","127.0.0.1:1");
        env.put("PORTAL_AUTENTICACAO_EMISSOR",politicaTokens.emissor());
        env.put("PORTAL_AUTENTICACAO_AUDIENCIA",politicaTokens.audiencia());
        env.put("PORTAL_AUTENTICACAO_KIDATIVO",politicaTokens.kidAtivo());
        env.put("PORTAL_AUTENTICACAO_ARQUIVOCHAVES",politicaTokens.arquivoChaves().toString());
        return command.start();
    }

    @Test void shouldExecuteRestrictedOperationalProfileWithoutWebOrActiveListener() throws Exception {
        var person=UUID.randomUUID();var e=store.registrar(record(person,0),"PERSISTENCIA_FALHOU");store.confirmarDlt(e.id());
        var log=java.nio.file.Files.createTempFile("recuperacao-cli-",".log");Process process=null;
        try {
            process=iniciarCli(person,UUID.randomUUID(),log);assertThat(process.waitFor(60,java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            assertThat(process.exitValue()).isZero();assertThat(store.aberta(person)).isFalse();
            assertThat(java.nio.file.Files.readString(log)).contains("RECUPERACAO_KAFKA resultado=CONCLUIDA")
                .doesNotContain("Tomcat started","Kafka Consumer version","safe@empresa.example.com",postgres.getPassword());
        } finally {
            if(process!=null && process.isAlive()) { process.destroy();if(!process.waitFor(10,java.util.concurrent.TimeUnit.SECONDS)) { process.destroyForcibly();assertThat(process.waitFor(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue(); } }
            java.nio.file.Files.deleteIfExists(log);
        }
    }

    @Test void shouldSerializeConcurrentRecoveryAndPreserveSingleInboxAndAccount() throws Exception {
        var person=UUID.randomUUID();var e=store.registrar(record(person,0),"PERSISTENCIA_FALHOU");store.confirmarDlt(e.id());
        var start=new java.util.concurrent.CyclicBarrier(2);var executor=java.util.concurrent.Executors.newFixedThreadPool(2);var operation=pedido();
        try {
            var first=executor.submit(()->{start.await(10,java.util.concurrent.TimeUnit.SECONDS);return recovery.pessoa(person,operation);});
            var second=executor.submit(()->{start.await(10,java.util.concurrent.TimeUnit.SECONDS);return recovery.pessoa(person,operation);});
            assertThat(first.get(40,java.util.concurrent.TimeUnit.SECONDS)).isEqualTo("CONCLUIDA");
            assertThat(second.get(40,java.util.concurrent.TimeUnit.SECONDS)).isEqualTo("CONCLUIDA");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM contas",Long.class)).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox",Long.class)).isEqualTo(1);
            assertThat(store.aberta(person)).isFalse();
        } finally { executor.shutdownNow();assertThat(executor.awaitTermination(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue(); }
    }
    @Test void shouldCoordinateRecoveryAndNormalConsumptionThroughSameAnchor() throws Exception {
        var person=UUID.randomUUID();var original=record(person,0);var e=store.registrar(original,"PERSISTENCIA_FALHOU");store.confirmarDlt(e.id());
        var release=new java.util.concurrent.CountDownLatch(1);var held=new java.util.concurrent.CountDownLatch(1);
        var executor=java.util.concurrent.Executors.newFixedThreadPool(3);
        try {
            var holder=executor.submit(()->new TransactionTemplate(transactions).execute(status->{
                protecao.bloquear(person);held.countDown();
                try { if(!release.await(10,java.util.concurrent.TimeUnit.SECONDS)) { throw new IllegalStateException("TESTE_TIMEOUT"); } }
                catch(InterruptedException ex) { Thread.currentThread().interrupt();throw new IllegalStateException("TESTE_INTERROMPIDO"); }return true;
            }));
            assertThat(held.await(5,java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            var recover=executor.submit(()->recovery.pessoa(person,pedido()));
            var later=new org.apache.kafka.clients.consumer.ConsumerRecord<>(original.topic(),0,1,original.key(),original.value());
            var consume=executor.submit(()->consumo.processar(later));
            org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(5)).untilAsserted(()->assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM pg_stat_activity WHERE wait_event_type='Lock' AND query LIKE '%protecoes_pessoa%'",Long.class)).isGreaterThanOrEqualTo(2));
            release.countDown();assertThat(holder.get(15,java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            assertThat(recover.get(40,java.util.concurrent.TimeUnit.SECONDS)).isEqualTo("CONCLUIDA");
            // Se o consumo ganhou o lock, foi retido e recuperado; caso contrário já encontra quarentena resolvida.
            assertThat(consume.get(40,java.util.concurrent.TimeUnit.SECONDS)).isIn(br.com.portalcolaborador.identidade.kafka.FluxoCadastroKafka.Resultado.RETIDO,br.com.portalcolaborador.identidade.kafka.FluxoCadastroKafka.Resultado.DUPLICADO);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM contas",Long.class)).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox",Long.class)).isEqualTo(1);
        } finally { release.countDown();executor.shutdownNow();assertThat(executor.awaitTermination(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue(); }
    }
    @Test void shouldEvolveExistingAccountInboxAndSuspensionWithoutLosingHistory() throws Exception {
        String database="evolucao_"+UUID.randomUUID().toString().replace("-","");
        jdbc.execute("CREATE DATABASE \""+database+"\"");
        String url="jdbc:postgresql://"+postgres.getHost()+":"+postgres.getMappedPort(5432)+"/"+database;
        try {
            org.flywaydb.core.Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).target("2").load().migrate();
            var person=UUID.randomUUID();var account=UUID.randomUUID();var event=UUID.randomUUID();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword())) {
                try(var insert=connection.prepareStatement("INSERT INTO protecoes_pessoa(pessoa_id) VALUES (?)")) { insert.setObject(1,person);insert.executeUpdate(); }
                try(var insert=connection.prepareStatement("INSERT INTO contas(id,pessoa_id,email_corporativo,papel,situacao_cadastral,estado_ativacao,versao_observada,versao_seguranca_efetivada,versao,criado_em,alterado_em) VALUES (?,?,'migration@empresa.example.com','GERENTE','ATIVO','PENDENTE_ATIVACAO',1,8,0,now(),now())")) {
                    insert.setObject(1,account);insert.setObject(2,person);insert.executeUpdate();
                }
                try(var insert=connection.prepareStatement("INSERT INTO eventos_inbox VALUES (?,?,1,'PESSOA_CADASTRADA',?,now())")) {
                    insert.setObject(1,event);insert.setObject(2,person);insert.setString(3,"0".repeat(64));insert.executeUpdate();
                }
            }
            org.flywaydb.core.Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).target("4").load().migrate();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword());var statement=connection.createStatement()) {
                statement.executeUpdate("INSERT INTO particoes_suspensas(topico,particao,offset_bloqueado,codigo) VALUES ('portal.pessoas.cadastro.v1',2,7,'CHAVE_INVALIDA')");
            }
            org.flywaydb.core.Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).target("5").load().migrate();
            org.flywaydb.core.Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).load().migrate();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword());var statement=connection.createStatement()) {
                try(var rows=statement.executeQuery("SELECT id,versao_seguranca_efetivada FROM contas")) { assertThat(rows.next()).isTrue();assertThat(rows.getObject(1)).isEqualTo(account);assertThat(rows.getLong(2)).isEqualTo(8); }
                try(var rows=statement.executeQuery("SELECT event_id FROM eventos_inbox")) { assertThat(rows.next()).isTrue();assertThat(rows.getObject(1)).isEqualTo(event); }
                try(var rows=statement.executeQuery("SELECT offset_origem FROM incidentes_particao")) { assertThat(rows.next()).isTrue();assertThat(rows.getLong(1)).isEqualTo(7); }
                try(var rows=statement.executeQuery("SELECT (SELECT count(*) FROM credenciais)+(SELECT count(*) FROM tokens_ativacao)+(SELECT count(*) FROM notificacoes_convite)")) { assertThat(rows.next()).isTrue();assertThat(rows.getLong(1)).isZero(); }
            }
        } finally { jdbc.execute("DROP DATABASE \""+database+"\" WITH (FORCE)"); }
    }

    @Test void shouldRollbackKilledOperationalProcessAndRepeatSameOperationWithOriginalEvent() throws Exception {
        var person=UUID.randomUUID();var e=store.registrar(record(person,0),"PERSISTENCIA_FALHOU");store.confirmarDlt(e.id());
        var operation=UUID.randomUUID();var log=java.nio.file.Files.createTempFile("recuperacao-interrompida-",".log");Process process=null;
        jdbc.execute("""
            CREATE FUNCTION it_recovery_wait() RETURNS trigger LANGUAGE plpgsql AS $$
            BEGIN
                IF NEW.resultado='CONCLUIDA' THEN PERFORM pg_advisory_xact_lock(987654321); END IF;
                RETURN NEW;
            END $$
            """);
        jdbc.execute("CREATE TRIGGER trg_it_recovery_wait BEFORE INSERT ON auditoria_recuperacao FOR EACH ROW EXECUTE FUNCTION it_recovery_wait()");
        try(var holder=java.sql.DriverManager.getConnection(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword());var statement=holder.createStatement()) {
            statement.execute("SELECT pg_advisory_lock(987654321)");
            try {
                process=iniciarCli(person,operation,log);var running=process;
                org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(45)).untilAsserted(()->{
                    assertThat(running.isAlive()).isTrue();
                    assertThat(jdbc.queryForObject("SELECT count(*) FROM pg_stat_activity WHERE wait_event_type='Lock' AND query LIKE 'INSERT INTO auditoria_recuperacao%'",Long.class)).isPositive();
                });
                process.destroyForcibly();assertThat(process.waitFor(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            } finally { statement.execute("SELECT pg_advisory_unlock(987654321)"); }
            org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(10)).untilAsserted(()->assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM pg_stat_activity WHERE query LIKE 'INSERT INTO auditoria_recuperacao%'",Long.class)).isZero());
            assertThat(jdbc.queryForObject("SELECT count(*) FROM contas",Long.class)).isZero();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox",Long.class)).isZero();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM recuperacoes_kafka WHERE operacao_id=?",Long.class,operation)).isZero();
            assertThat(store.aberta(person)).isTrue();assertThat(store.buscar(e.id()).estado()).isEqualTo("PENDENTE");
            var retry=new br.com.portalcolaborador.identidade.recuperacao.PedidoRecuperacao(operation,"iam:operador",br.com.portalcolaborador.identidade.recuperacao.PedidoRecuperacao.Motivo.INFRAESTRUTURA_RESTAURADA);
            assertThat(recovery.pessoa(person,retry)).isEqualTo("CONCLUIDA");assertThat(recovery.pessoa(person,retry)).isEqualTo("CONCLUIDA");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos_inbox WHERE event_id=?",Long.class,e.eventId())).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM auditoria_recuperacao WHERE operacao_id=?",Long.class,operation)).isEqualTo(1);
            assertThat(java.nio.file.Files.readString(log)).doesNotContain("safe@empresa.example.com",postgres.getPassword());
        } finally {
            if(process!=null && process.isAlive()) { process.destroyForcibly();assertThat(process.waitFor(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue(); }
            jdbc.execute("DROP TRIGGER IF EXISTS trg_it_recovery_wait ON auditoria_recuperacao");jdbc.execute("DROP FUNCTION IF EXISTS it_recovery_wait()");java.nio.file.Files.deleteIfExists(log);
        }
    }
    @Test void shouldInviteOnlyAfterCompleteRecoveryAndNeverDuringPartialReconciliation() {
        var person=UUID.randomUUID();var original=record(person,0);var first=store.registrar(original,"CONTRATO_INVALIDO");store.confirmarDlt(first.id());
        new TransactionTemplate(transactions).executeWithoutResult(status->{
            for(int offset=1;offset<=100;offset++) { assertThat(store.reterSeAberta(new ConsumerRecord<>(original.topic(),0,offset,original.key(),original.value()))).isTrue(); }
        });
        var firstOperation=new br.com.portalcolaborador.identidade.recuperacao.PedidoRecuperacao(UUID.randomUUID(),"iam:operador",br.com.portalcolaborador.identidade.recuperacao.PedidoRecuperacao.Motivo.ANALISE_CONCLUIDA);
        assertThat(recovery.pessoa(person,firstOperation)).isEqualTo("PARCIAL");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM contas WHERE pessoa_id=?",Long.class,person)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tokens_ativacao t JOIN contas c ON c.id=t.conta_id WHERE c.pessoa_id=?",Long.class,person)).isZero();
        var next=new br.com.portalcolaborador.identidade.recuperacao.PedidoRecuperacao(UUID.randomUUID(),"iam:operador",br.com.portalcolaborador.identidade.recuperacao.PedidoRecuperacao.Motivo.ANALISE_CONCLUIDA);
        assertThat(recovery.pessoa(person,next)).isEqualTo("CONCLUIDA");assertThat(recovery.pessoa(person,next)).isEqualTo("CONCLUIDA");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tokens_ativacao t JOIN contas c ON c.id=t.conta_id WHERE c.pessoa_id=?",Long.class,person)).isEqualTo(1);
    }

}
