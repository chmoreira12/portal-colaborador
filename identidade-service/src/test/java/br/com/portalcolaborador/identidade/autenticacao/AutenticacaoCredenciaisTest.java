package br.com.portalcolaborador.identidade.autenticacao;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import br.com.portalcolaborador.identidade.conta.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AutenticacaoCredenciaisTest {
    private IdentidadeUserDetails principal(boolean ativa) {
        return new IdentidadeUserDetails(UUID.randomUUID(),UUID.randomUUID(),Papel.COLABORADOR,ativa?EstadoAtivacao.ATIVA:EstadoAtivacao.PENDENTE_ATIVACAO,SituacaoCadastral.ATIVO,false,false,2,3,"hash-interno");
    }
    @Test void shouldNormalizeOnlyEmailReturnMinimalIdentityAndEraseOwnedCredentials() throws Exception {
        var user=principal(true);var request=new AtomicReference<Authentication>();var copy=new AtomicReference<java.nio.CharBuffer>();
        AuthenticationManager manager=auth->{request.set(auth);copy.set((java.nio.CharBuffer)auth.getCredentials());assertThat(auth.getName()).isEqualTo("teste@empresa.example.com");return UsernamePasswordAuthenticationToken.authenticated(user,auth.getCredentials(),user.getAuthorities());};
        char[] senha=" Uma frase segura com ação 98! ".toCharArray();
        var result=new AutenticacaoCredenciais(manager).autenticar(" TESTE@EMPRESA.EXAMPLE.COM ",senha);
        assertThat(result.pessoaId()).isEqualTo(user.pessoaId());assertThat(result.authorities()).containsExactly("ROLE_COLABORADOR");
        assertThat(senha[0]).isEqualTo(' ');assertThat(senha[senha.length-1]).isEqualTo(' ');
        assertThat(copy.get().chars().allMatch(c->c==0)).isTrue();assertThat(request.get().getCredentials()).isNull();assertThat(user.getPassword()).isNull();
        assertThat(request.get().toString()).isEqualTo("CREDENCIAIS_PROTEGIDAS");
        var json=new tools.jackson.databind.json.JsonMapper();
        assertThat(json.writeValueAsString(result).contains("hash-interno")).isFalse();
        assertThat(json.writeValueAsString(request.get()).contains("teste@empresa.example.com")).isFalse();
        assertThatThrownBy(()->serializar(request.get())).isInstanceOf(java.io.NotSerializableException.class).hasMessage("CREDENCIAIS_NAO_SERIALIZAVEIS");
        assertThat(org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
    private void serializar(Object object) throws java.io.IOException {
        try(var output=new java.io.ObjectOutputStream(new java.io.ByteArrayOutputStream())) {output.writeObject(object);}
    }
    @Test void shouldRejectOversizedMalformedAndMissingInputBeforeCryptographicWork() {
        var manager=mock(AuthenticationManager.class);var service=new AutenticacaoCredenciais(manager);
        for(var senha:new char[][]{null,new char[0],"curta".toCharArray(),"a".repeat(73).toCharArray(),"é".repeat(37).toCharArray(),("a".repeat(15)+'\uD800').toCharArray()}) {
            assertThatThrownBy(()->service.autenticar("x@empresa.example.com",senha)).isInstanceOf(CredenciaisInvalidasException.class).hasMessage("AUTENTICACAO_INVALIDA").hasNoCause();
        }
        for(var email:new String[]{null," ","a".repeat(255),"a".repeat(1025)}) {
            assertThatThrownBy(()->service.autenticar(email,"uma frase segura de teste".toCharArray())).isInstanceOf(CredenciaisInvalidasException.class);
        }
        verifyNoInteractions(manager);
    }
    @Test void shouldPerformNativePasswordComparisonForUnknownAndDisabledAccounts() {
        for(boolean desconhecida:new boolean[]{true,false}) {
            var encoder=mock(PasswordEncoder.class);when(encoder.encode(any())).thenReturn("dummy-protegido");when(encoder.matches(any(),any())).thenReturn(true);
            org.springframework.security.core.userdetails.UserDetailsService users=name->{if(desconhecida){throw new org.springframework.security.core.userdetails.UsernameNotFoundException("AUTENTICACAO_INVALIDA");}return principal(false);};
            var manager=new ConfiguracaoAutenticacao().authenticationManager(users,encoder);
            assertThatThrownBy(()->new AutenticacaoCredenciais(manager).autenticar("teste@empresa.example.com","uma frase segura de teste".toCharArray())).isInstanceOf(CredenciaisInvalidasException.class).hasMessage("AUTENTICACAO_INVALIDA").hasNoCause();
            verify(encoder).matches(any(),any());
        }
    }
    @Test void shouldSanitizeInfrastructureFailureWithoutReturningAuthentication() {
        AuthenticationManager manager=auth->{throw new InternalAuthenticationServiceException("SQL conteudo privado",new IllegalStateException("dados privados"));};
        assertThatThrownBy(()->new AutenticacaoCredenciais(manager).autenticar("teste@empresa.example.com","uma frase segura de teste".toCharArray())).isInstanceOf(AutenticacaoIndisponivelException.class).hasMessage("AUTENTICACAO_INDISPONIVEL").hasNoCause();
    }
    @Test void shouldFailClosedForAnInvalidManagerResult() {
        assertThatThrownBy(()->new AutenticacaoCredenciais(auth->null).autenticar("teste@empresa.example.com","uma frase segura de teste".toCharArray())).isInstanceOf(AutenticacaoIndisponivelException.class).hasNoCause();
    }
}
