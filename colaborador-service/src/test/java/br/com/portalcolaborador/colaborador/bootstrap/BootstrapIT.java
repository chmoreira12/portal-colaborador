package br.com.portalcolaborador.colaborador.bootstrap;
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
import static org.assertj.core.api.Assertions.*;
@SpringBootTest @ActiveProfiles("test") @Testcontainers
class BootstrapIT {
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7").withDatabaseName("colaborador_db").withUsername("colaborador_user").withPassword(java.util.UUID.randomUUID().toString());
    @Autowired ServicoBootstrap servico;@Autowired br.com.portalcolaborador.colaborador.pessoa.service.PessoaService pessoas;
    @Autowired br.com.portalcolaborador.colaborador.setor.service.SetorService setores;
    @Autowired javax.sql.DataSource dataSource;
    @Autowired br.com.portalcolaborador.colaborador.outbox.PollingOutbox polling;
    @Autowired br.com.portalcolaborador.colaborador.idempotencia.LimpezaIdempotencia limpeza;
    @Autowired JdbcTemplate jdbc;@Autowired ControleBootstrap controle;@Autowired PlatformTransactionManager transactions;
    private final byte[] key=java.security.SecureRandom.getSeed(32);
    @BeforeEach @AfterEach void limpar(){
        // Apenas banco efêmero deste teste; não existe comando de reset na aplicação.
        jdbc.execute("TRUNCATE controle_bootstrap");jdbc.update("DELETE FROM auditoria_bootstrap");jdbc.update("DELETE FROM comandos_idempotentes");jdbc.update("DELETE FROM eventos_outbox");jdbc.update("DELETE FROM pessoas");jdbc.update("DELETE FROM setores");
        jdbc.update("INSERT INTO controle_bootstrap(id,estado) VALUES (1,'NAO_INICIALIZADO')");
    }
    private PedidoBootstrap pedido(java.util.UUID op,String nome,java.util.UUID setor){
        return new PedidoBootstrap(op,"iam:teste",new br.com.portalcolaborador.colaborador.pessoa.dto.GerenteCreateRequest(nome,"52998224725","boot@empresa.example.com","BOOT_001","Cargo",setor,java.time.LocalDate.of(2026,1,15),null,br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa.ATIVO),key,"v1");
    }
    private long total(String table){return jdbc.queryForObject("SELECT count(*) FROM "+table,Long.class);}
    @Test void shouldCreateFirstManagerAndReplayOriginalResultWithoutChangingLaterRegistration(){
        var p=pedido(java.util.UUID.randomUUID(),"Nome Sintético",null);var first=servico.executar(p);var replay=servico.executar(p);
        assertThat(first.estado()).isEqualTo(ResultadoBootstrap.Estado.CONCLUIDO);assertThat(replay.estado()).isEqualTo(ResultadoBootstrap.Estado.REPLAY);assertThat(first.pessoa()).isEqualTo(replay.pessoa());assertThat(first.evento()).isEqualTo(replay.evento());
        assertThat(total("pessoas")).isEqualTo(1);assertThat(total("eventos_outbox")).isEqualTo(1);assertThat(total("comandos_idempotentes")).isZero();
        assertThat(jdbc.queryForObject("SELECT papel='GERENTE' AND situacao='ATIVO' FROM pessoas WHERE id=?",Boolean.class,first.pessoa())).isTrue();
        pessoas.atualizarGerente(first.pessoa(),0L,new br.com.portalcolaborador.colaborador.pessoa.dto.GerenteDadosNaoSensiveisRequest("Nome Posterior","Cargo",null,java.time.LocalDate.of(2026,1,15),null));
        assertThat(servico.executar(p).pessoa()).isEqualTo(first.pessoa());assertThat(jdbc.queryForObject("SELECT nome FROM pessoas WHERE id=?",String.class,first.pessoa())).isEqualTo("Nome Posterior");
        assertThatThrownBy(()->jdbc.update("DELETE FROM controle_bootstrap")).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        assertThatThrownBy(()->jdbc.update("UPDATE controle_bootstrap SET estado='NAO_INICIALIZADO'")).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }
    @Test void shouldRejectDivergentReplayDifferentOperationOrPreexistingManager(){
        var p=pedido(java.util.UUID.randomUUID(),"Nome Sintético",null);servico.executar(p);
        assertThatThrownBy(()->servico.executar(pedido(p.operacao(),"Outro Nome",null))).hasMessage("OPERACAO_DIVERGENTE").hasNoCause();
        assertThatThrownBy(()->servico.executar(pedido(java.util.UUID.randomUUID(),"Nome Sintético",null))).hasMessage("ORGANIZACAO_INICIALIZADA");
    }
    @Test void shouldRejectLegacyManagerWithoutAdoptingOrPromoting(){
        var p=pedido(java.util.UUID.randomUUID(),"Nome Sintético",null);pessoas.cadastrarGerente(p.dados());
        assertThatThrownBy(()->servico.executar(p)).hasMessage("GERENTE_PREEXISTENTE");assertThat(total("pessoas")).isEqualTo(1);assertThat(total("eventos_outbox")).isZero();
        assertThat(jdbc.queryForObject("SELECT estado FROM controle_bootstrap",String.class)).isEqualTo("NAO_INICIALIZADO");
    }
    @Test void shouldRollbackAllEffectsOnOutboxOrAuditFailure(){
        for(var table:java.util.List.of("eventos_outbox","auditoria_bootstrap")){
            String expression=table.equals("eventos_outbox")?"estado<>'PENDENTE'":"resultado<>'CONCLUIDO'";
            jdbc.execute("ALTER TABLE "+table+" ADD CONSTRAINT ck_it_boot CHECK("+expression+")");
            try{assertThatThrownBy(()->servico.executar(pedido(java.util.UUID.randomUUID(),"Nome Sintético",null))).hasMessage("FALHA_INFRAESTRUTURA").hasNoCause();}
            finally{jdbc.execute("ALTER TABLE "+table+" DROP CONSTRAINT ck_it_boot");}
            assertThat(total("pessoas")).isZero();assertThat(total("eventos_outbox")).isZero();assertThat(jdbc.queryForObject("SELECT estado FROM controle_bootstrap",String.class)).isEqualTo("NAO_INICIALIZADO");
        }
        assertThat(servico.executar(pedido(java.util.UUID.randomUUID(),"Nome Sintético",null)).estado()).isEqualTo(ResultadoBootstrap.Estado.CONCLUIDO);
    }
    @Test void shouldHonorOptionalActiveSectorAndRejectInvalidDestination(){
        assertThatThrownBy(()->servico.executar(pedido(java.util.UUID.randomUUID(),"Nome Sintético",java.util.UUID.randomUUID()))).hasMessage("CONFIGURACAO_INVALIDA");
        var sector=setores.cadastrar(new br.com.portalcolaborador.colaborador.setor.dto.SetorCreateRequest("Setor","BOOT",null,br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor.INATIVO));
        assertThatThrownBy(()->servico.executar(pedido(java.util.UUID.randomUUID(),"Nome Sintético",sector.id()))).hasMessage("CONFIGURACAO_INVALIDA");
        setores.alterarSituacao(sector.id(),sector.versao(),new br.com.portalcolaborador.colaborador.setor.dto.SituacaoRequest(br.com.portalcolaborador.colaborador.setor.entity.SituacaoSetor.ATIVO));
        var result=servico.executar(pedido(java.util.UUID.randomUUID(),"Nome Sintético",sector.id()));assertThat(jdbc.queryForObject("SELECT setor_id FROM pessoas WHERE id=?",java.util.UUID.class,result.pessoa())).isEqualTo(sector.id());
    }
    @Test void shouldSeedOneUninitializedControlAndLockOnlyInsideTransaction() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM controle_bootstrap",Long.class)).isEqualTo(1);
        String estado=new TransactionTemplate(transactions).execute(status->controle.bloquear().estado());
        assertThat(estado).isEqualTo("NAO_INICIALIZADO");
        assertThatThrownBy(()->controle.bloquear()).isInstanceOf(org.springframework.transaction.IllegalTransactionStateException.class);
        assertThatThrownBy(()->jdbc.update("INSERT INTO controle_bootstrap(id,estado) VALUES (2,'NAO_INICIALIZADO')")).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }
    @Test void shouldSerializeTwoBootstrapTransactionsAndReplayOnlyEquivalentOperation()throws Exception{
        for(boolean same:java.util.List.of(true,false)){
            limpar();var p=pedido(java.util.UUID.randomUUID(),"Nome Sintético",null);var other=same?p:pedido(java.util.UUID.randomUUID(),"Nome Sintético",null);
            var pool=java.util.concurrent.Executors.newFixedThreadPool(2);var start=new java.util.concurrent.CountDownLatch(1);
            try(var connection=dataSource.getConnection();var statement=connection.createStatement()){
                connection.setAutoCommit(false);statement.executeQuery("SELECT id FROM controle_bootstrap WHERE id=1 FOR UPDATE").close();
                java.util.concurrent.Callable<String> first=()->{if(!start.await(10,java.util.concurrent.TimeUnit.SECONDS)){throw new IllegalStateException("BARREIRA_EXPIRADA");}return executarSeguro(p);};
                var one=pool.submit(first);var two=pool.submit(()->{if(!start.await(10,java.util.concurrent.TimeUnit.SECONDS)){throw new IllegalStateException("BARREIRA_EXPIRADA");}return executarSeguro(other);});start.countDown();
                org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(10)).untilAsserted(()->assertThat(jdbc.queryForObject("SELECT count(*) FROM pg_stat_activity WHERE wait_event_type='Lock' AND query LIKE 'SELECT *,encode%FROM controle_bootstrap%'",Long.class)).isEqualTo(2));
                connection.commit();assertThat(java.util.List.of(one.get(20,java.util.concurrent.TimeUnit.SECONDS),two.get(20,java.util.concurrent.TimeUnit.SECONDS))).containsExactlyInAnyOrder("CONCLUIDO",same?"REPLAY":"ORGANIZACAO_INICIALIZADA");
                assertThat(total("pessoas")).isEqualTo(1);assertThat(total("eventos_outbox")).isEqualTo(1);
            }finally{start.countDown();pool.shutdownNow();assertThat(pool.awaitTermination(10,java.util.concurrent.TimeUnit.SECONDS)).isTrue();}
        }
    }
    private String executarSeguro(PedidoBootstrap p){try{return servico.executar(p).estado().name();}catch(BootstrapRejeitadoException ex){return ex.codigo().name();}}
    @Test void shouldKeepPermanentControlAfterPublishedOutboxAndIdempotencyRetention(){
        var p=pedido(java.util.UUID.randomUUID(),"Nome Sintético",null);var result=servico.executar(p);
        jdbc.update("UPDATE eventos_outbox SET estado='PUBLICADO',publicado_em=CURRENT_TIMESTAMP-interval '8 days' WHERE event_id=?",result.evento());
        polling.limpar();limpeza.limparLote(100);assertThat(total("eventos_outbox")).isZero();
        var replay=servico.executar(p);assertThat(replay.estado()).isEqualTo(ResultadoBootstrap.Estado.REPLAY);assertThat(replay.evento()).isEqualTo(result.evento());assertThat(total("pessoas")).isEqualTo(1);
    }
    @Test void shouldRollbackControlFailureAndRejectInvalidDomainOrCpf(){
        var p=pedido(java.util.UUID.randomUUID(),"Nome Sintético",null);jdbc.execute("ALTER TABLE controle_bootstrap ADD CONSTRAINT ck_it_init CHECK(estado<>'INICIALIZADO')");
        try{assertThatThrownBy(()->servico.executar(p)).hasMessage("FALHA_INFRAESTRUTURA");}finally{jdbc.execute("ALTER TABLE controle_bootstrap DROP CONSTRAINT ck_it_init");}
        assertThat(total("pessoas")).isZero();assertThat(total("eventos_outbox")).isZero();
        var dto=p.dados();for(var request:java.util.List.of(new br.com.portalcolaborador.colaborador.pessoa.dto.GerenteCreateRequest(dto.nome(),"00000000000",dto.emailCorporativo(),dto.matricula(),dto.cargo(),null,dto.dataAdmissao(),null,dto.situacao()),new br.com.portalcolaborador.colaborador.pessoa.dto.GerenteCreateRequest(dto.nome(),dto.cpf(),"boot@outside.example.com",dto.matricula(),dto.cargo(),null,dto.dataAdmissao(),null,dto.situacao()))){
            assertThatThrownBy(()->servico.executar(new PedidoBootstrap(java.util.UUID.randomUUID(),"iam:teste",request,key,"v1"))).hasMessage("CONFIGURACAO_INVALIDA");
        }
    }

    @Test void shouldMigrateV5ToV6PreservingExistingRegistration() throws Exception {
        var url=postgres.getJdbcUrl().replace("/colaborador_db","/bootstrap_evolution");
        try(var admin=dataSource.getConnection();var statement=admin.createStatement()) {statement.execute("CREATE DATABASE bootstrap_evolution");}
        try {
            org.flywaydb.core.Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).target("5").load().migrate();
            var person=java.util.UUID.randomUUID();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword());var statement=connection.prepareStatement("INSERT INTO pessoas(id,nome,cpf,email_corporativo,matricula,cargo,data_admissao,situacao,papel,criado_em,versao) VALUES (?,'Legado Sintetico','52998224725','legacy@empresa.example.com','LEGACY','Gerente','2026-01-15','ATIVO','GERENTE',CURRENT_TIMESTAMP,0)")) {statement.setObject(1,person);assertThat(statement.executeUpdate()).isEqualTo(1);}
            org.flywaydb.core.Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).load().migrate();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword());var statement=connection.prepareStatement("SELECT (SELECT count(*) FROM pessoas WHERE id=?)=1 AND (SELECT estado='NAO_INICIALIZADO' FROM controle_bootstrap)")) {
                statement.setObject(1,person);try(var rows=statement.executeQuery()){assertThat(rows.next()).isTrue();assertThat(rows.getBoolean(1)).isTrue();}
            }
        } finally {try(var admin=dataSource.getConnection();var statement=admin.createStatement()){statement.execute("DROP DATABASE bootstrap_evolution");}}
    }

}
