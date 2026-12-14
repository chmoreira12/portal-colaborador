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
class AutenticacaoCredenciaisIT {
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7")
        .withDatabaseName("autenticacao").withUsername("teste").withPassword(UUID.randomUUID().toString());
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
    @AfterEach void limpar(){jdbc.update("DELETE FROM quarentenas_pessoa");jdbc.update("DELETE FROM contas");jdbc.update("DELETE FROM restricoes_pessoa");jdbc.update("DELETE FROM protecoes_pessoa");}
    @Test void shouldLoadNormalizedIdentityAndCredentialRevisionFromPrimary(){
        var user=users.loadUserByUsername(" "+email.toUpperCase(java.util.Locale.ROOT)+" ");
        assertThat(user.contaId()).isEqualTo(conta);assertThat(user.pessoaId()).isEqualTo(pessoa);
        assertThat(user.getAuthorities()).extracting(a->a.getAuthority()).containsExactly("ROLE_GERENTE");
        assertThat(user.versaoCredencial()).isZero();assertThat(user.versaoConta()).isEqualTo(1);
        assertThat(user.getPassword().equals(hash)).isTrue();assertThat(user.getUsername()).isEqualTo(pessoa.toString());
        var novoHash=senhas.codificar(senha());jdbc.update("UPDATE credenciais SET senha_hash=? WHERE conta_id=?",novoHash,conta);
        assertThat(users.loadUserByUsername(email).versaoCredencial()).isEqualTo(1);
        assertThat(user.versaoCredencial()).isZero();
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
        assertThat(org.springframework.util.ClassUtils.isPresent("org.springframework.security.web.SecurityFilterChain",getClass().getClassLoader())).isFalse();
    }
}
