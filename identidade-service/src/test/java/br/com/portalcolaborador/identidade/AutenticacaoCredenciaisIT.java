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
import br.com.portalcolaborador.identidade.autenticacao.*;
import br.com.portalcolaborador.identidade.conta.*;
import br.com.portalcolaborador.identidade.convite.Senhas;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest @ActiveProfiles("test") @Testcontainers
@org.junit.jupiter.api.extension.ExtendWith(org.springframework.boot.test.system.OutputCaptureExtension.class)
class AutenticacaoCredenciaisIT {
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7")
        .withDatabaseName("autenticacao").withUsername("teste").withPassword(UUID.randomUUID().toString());
    @Autowired org.springframework.context.ApplicationContext context;
    @Autowired AutenticacaoCredenciais autenticacao;
    @Autowired org.springframework.security.authentication.AuthenticationManager authenticationManager;
    @Autowired IdentidadesUserDetailsService users;@Autowired JdbcTemplate jdbc;
    @Autowired ContaRepository contas;@Autowired ProtecaoPessoa protecao;@Autowired Senhas senhas;
    @Autowired PlatformTransactionManager manager;
    private UUID pessoa,conta;private String email,hash;
    private char[] senha(){return " Uma frase de teste com ação 98! ".toCharArray();}
    @BeforeEach void preparar(){hash=senhas.codificar(senha());pessoa=UUID.randomUUID();email=pessoa+"@empresa.example.com";conta=criar(pessoa,email,Papel.GERENTE,true);}
    private UUID criar(UUID pessoa,String email,Papel papel,boolean ativa){
        return new TransactionTemplate(manager).execute(status->{
            protecao.bloquear(pessoa);var conta=contas.saveAndFlush(new Conta(pessoa,email,papel,SituacaoCadastral.ATIVO,1));
            if(ativa){jdbc.update("INSERT INTO credenciais(conta_id,senha_hash,criada_em) VALUES (?,?,CURRENT_TIMESTAMP)",conta.getId(),hash);jdbc.update("UPDATE contas SET estado_ativacao='ATIVA',versao=versao+1 WHERE id=?",conta.getId());}
            return conta.getId();
        });
    }
    @AfterEach void limpar(org.springframework.boot.test.system.CapturedOutput logs){
        assertThat(logs.getAll().contains(email)).isFalse();assertThat(logs.getAll().contains(hash)).isFalse();assertThat(logs.getAll().contains(new String(senha()))).isFalse();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sessoes",Long.class)).isZero();assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens",Long.class)).isZero();
jdbc.update("DELETE FROM quarentenas_pessoa");jdbc.update("DELETE FROM contas");jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("DELETE FROM protecoes_pessoa");}
    @Test void shouldLoadNormalizedIdentityAndCredentialRevisionFromPrimary(){
        var user=users.loadUserByUsername(" "+email.toUpperCase(java.util.Locale.ROOT)+" ");
        assertThat(user.contaId()).isEqualTo(conta);assertThat(user.pessoaId()).isEqualTo(pessoa);
        assertThat(user.getAuthorities()).extracting(a->a.getAuthority()).containsExactly("ROLE_GERENTE");
        assertThat(user.versaoCredencial()).isPositive();assertThat(user.versaoConta()).isEqualTo(1);
        assertThat(user.getPassword().equals(hash)).isTrue();assertThat(user.getUsername()).isEqualTo(pessoa.toString());
        var novoHash=senhas.codificar(senha());jdbc.update("UPDATE credenciais SET senha_hash=? WHERE conta_id=?",novoHash,conta);
        assertThat(users.loadUserByUsername(email).versaoCredencial()).isGreaterThan(user.versaoCredencial());
        assertThat(user.versaoCredencial()).isPositive();
    }
    @Test void shouldRejectUnknownAndMissingCredentialWithoutExposingIdentity(){
        criar(UUID.randomUUID(),"pending@empresa.example.com",Papel.COLABORADOR,false);
        for(var input:java.util.List.of("pending@empresa.example.com","unknown@empresa.example.com")){
            assertThatThrownBy(()->users.loadUserByUsername(input)).isInstanceOf(org.springframework.security.core.userdetails.UsernameNotFoundException.class).hasMessage("AUTENTICACAO_INVALIDA").hasNoCause();
        }
    }
    @Test void shouldReadInactiveRestrictedAndUnresolvedQuarantineStates(){
        jdbc.update("UPDATE contas SET situacao_cadastral='INATIVO' WHERE id=?",conta);assertThat(users.loadUserByUsername(email).isEnabled()).isFalse();
        jdbc.update("UPDATE contas SET situacao_cadastral='ATIVO' WHERE id=?",conta);
        protecao.restringir(pessoa,UUID.randomUUID(),TipoRestricao.SEGURANCA,1);assertThat(users.loadUserByUsername(email).isAccountNonLocked()).isFalse();
        jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("INSERT INTO quarentenas_pessoa(pessoa_id,estado) VALUES (?,'RECUPERANDO')",pessoa);
        assertThat(users.loadUserByUsername(email).isAccountNonLocked()).isFalse();
    }
    @Test void shouldSanitizeInfrastructureFailureAndNotInstallHttpSecurity(){
        jdbc.execute("ALTER TABLE credenciais RENAME TO credenciais_indisponiveis");
        try{assertThatThrownBy(()->users.loadUserByUsername(email)).isInstanceOf(org.springframework.security.authentication.InternalAuthenticationServiceException.class).hasMessage("AUTENTICACAO_INDISPONIVEL").hasNoCause();}
        finally{jdbc.execute("ALTER TABLE credenciais_indisponiveis RENAME TO credenciais");}
        assertThat(context.getBeansOfType(org.springframework.security.web.SecurityFilterChain.class)).containsKey("servidorOAuth");
        assertThat(context.getBeansOfType(org.springframework.security.web.FilterChainProxy.class)).hasSize(1);
    }
    @Test void shouldAuthenticateBothRolesUsingRealBcryptWithoutCreatingSessionOrContext(){
        var manager=autenticacao.autenticar(" "+email.toUpperCase(java.util.Locale.ROOT)+" ",senha());
        assertThat(manager.contaId()).isEqualTo(conta);assertThat(manager.pessoaId()).isEqualTo(pessoa);assertThat(manager.authorities()).containsExactly("ROLE_GERENTE");
        assertThat(manager.versaoCredencial()).isPositive();
        var colaborador=UUID.randomUUID();var emailColaborador=colaborador+"@empresa.example.com";criar(colaborador,emailColaborador,Papel.COLABORADOR,true);
        assertThat(autenticacao.autenticar(emailColaborador,senha()).authorities()).containsExactly("ROLE_COLABORADOR");
        assertThatThrownBy(()->autenticacao.autenticar(email,new String(senha()).trim().toCharArray())).isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(jdbc.queryForObject("SELECT senha_hash FROM credenciais WHERE conta_id=?",String.class,conta).equals(hash)).isTrue();
        assertThat(org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication()).isNull();
        var nativeResult=authenticationManager.authenticate(org.springframework.security.authentication.UsernamePasswordAuthenticationToken.unauthenticated(email,java.nio.CharBuffer.wrap(senha())));
        assertThat(nativeResult.getAuthorities()).extracting(a->a.getAuthority()).contains("ROLE_GERENTE");
        assertThat(nativeResult.getCredentials()).isNull();assertThat(((IdentidadeUserDetails)nativeResult.getPrincipal()).getPassword()).isNull();
    }
    private void rejeitar(String input,char[] password){
        assertThatThrownBy(()->autenticacao.autenticar(input,password)).isInstanceOf(CredenciaisInvalidasException.class).hasMessage("AUTENTICACAO_INVALIDA").hasNoCause();
    }
    @Test void shouldReturnSameGenericFailureForWrongUnknownPendingInactiveRestrictedAndQuarantined(){
        rejeitar(email,"uma senha incorreta mas longa".toCharArray());rejeitar("unknown@empresa.example.com",senha());
        criar(UUID.randomUUID(),"pending@empresa.example.com",Papel.GERENTE,false);rejeitar("pending@empresa.example.com",senha());
        jdbc.update("UPDATE contas SET situacao_cadastral='INATIVO' WHERE id=?",conta);rejeitar(email,senha());
        jdbc.update("UPDATE contas SET situacao_cadastral='ATIVO' WHERE id=?",conta);
        protecao.restringir(pessoa,UUID.randomUUID(),TipoRestricao.SEGURANCA,1);rejeitar(email,senha());
        jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("INSERT INTO quarentenas_pessoa(pessoa_id,estado) VALUES (?,'ABERTA')",pessoa);rejeitar(email,senha());
        jdbc.update("UPDATE quarentenas_pessoa SET estado='RECUPERANDO' WHERE pessoa_id=?",pessoa);rejeitar(email,senha());
    }
    @Test void shouldFailClosedOnActualDatabaseFailureDuringAuthentication(){
        jdbc.execute("ALTER TABLE credenciais RENAME TO credenciais_indisponiveis");
        try{assertThatThrownBy(()->autenticacao.autenticar(email,senha())).isInstanceOf(AutenticacaoIndisponivelException.class).hasMessage("AUTENTICACAO_INDISPONIVEL").hasNoCause();}
        finally{jdbc.execute("ALTER TABLE credenciais_indisponiveis RENAME TO credenciais");}
    }
    @Test void shouldPreserveExistingCredentialAndExposeSnapshotForFutureRevalidationOnly(){
        var before=autenticacao.autenticar(email,senha());var changed=senhas.codificar("Outra frase segura de teste 94!".toCharArray());
        jdbc.update("UPDATE credenciais SET senha_hash=? WHERE conta_id=?",changed,conta);
        rejeitar(email,senha());var after=autenticacao.autenticar(email,"Outra frase segura de teste 94!".toCharArray());
        assertThat(after.versaoCredencial()).isGreaterThan(before.versaoCredencial());assertThat(before.versaoCredencial()).isPositive();
        assertThat(new tools.jackson.databind.json.JsonMapper().writeValueAsString(after).contains(changed)).isFalse();
    }

    @Test void shouldMigrateV11CredentialWithoutChangingItsHash() throws Exception {
        var url=postgres.getJdbcUrl().replace("/autenticacao","/credential_evolution");
        try(var connection=java.sql.DriverManager.getConnection(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword());var statement=connection.createStatement()){statement.execute("CREATE DATABASE credential_evolution");}
        try {
            org.flywaydb.core.Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).target("11").load().migrate();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword())){
                connection.setAutoCommit(false);
                try(var statement=connection.prepareStatement("INSERT INTO protecoes_pessoa(pessoa_id) VALUES (?)")){statement.setObject(1,pessoa);statement.executeUpdate();}
                try(var statement=connection.prepareStatement("INSERT INTO contas(id,pessoa_id,email_corporativo,papel,situacao_cadastral,estado_ativacao,versao_observada,versao,criado_em,alterado_em) VALUES (?,?,'evolution@empresa.example.com','GERENTE','ATIVO','ATIVA',1,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)")){statement.setObject(1,conta);statement.setObject(2,pessoa);statement.executeUpdate();}
                try(var statement=connection.prepareStatement("INSERT INTO credenciais(conta_id,senha_hash,criada_em) VALUES (?,?,CURRENT_TIMESTAMP)")){statement.setObject(1,conta);statement.setString(2,hash);statement.executeUpdate();}
                connection.commit();
            }
            org.flywaydb.core.Flyway.configure().dataSource(url,postgres.getUsername(),postgres.getPassword()).target("12").load().migrate();
            try(var connection=java.sql.DriverManager.getConnection(url,postgres.getUsername(),postgres.getPassword());var statement=connection.prepareStatement("SELECT senha_hash=? AND versao=0 FROM credenciais WHERE conta_id=?")){
                statement.setString(1,hash);statement.setObject(2,conta);try(var rows=statement.executeQuery()){assertThat(rows.next()).isTrue();assertThat(rows.getBoolean(1)).isTrue();}
            }
        } finally {try(var connection=java.sql.DriverManager.getConnection(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword());var statement=connection.createStatement()){statement.execute("DROP DATABASE credential_evolution");}}
    }

}
