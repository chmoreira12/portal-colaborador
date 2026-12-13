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
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7");
    @Autowired QuarentenaStore store;@Autowired JdbcTemplate jdbc;@Autowired ProtecaoPessoa protecao;
    @Autowired PlatformTransactionManager transactions;
    @Autowired br.com.portalcolaborador.identidade.provisionamento.ProvisionamentoContas service;
    @BeforeEach @AfterEach void cleanup() {
        jdbc.update("DELETE FROM recuperacoes_kafka");jdbc.update("DELETE FROM particoes_suspensas");jdbc.update("DELETE FROM ocorrencias_kafka");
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
}
