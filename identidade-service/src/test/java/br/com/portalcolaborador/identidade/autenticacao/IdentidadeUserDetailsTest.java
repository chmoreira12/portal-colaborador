package br.com.portalcolaborador.identidade.autenticacao;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import br.com.portalcolaborador.identidade.conta.*;
import static org.assertj.core.api.Assertions.*;
class IdentidadeUserDetailsTest {
    @Test void shouldExposeOnlyServerRoleAndProtectCredentialFromSerialization() throws Exception {
        var hash="hash-sintetico-nao-publicavel";
        var user=new IdentidadeUserDetails(UUID.randomUUID(),UUID.randomUUID(),Papel.GERENTE,EstadoAtivacao.ATIVA,SituacaoCadastral.ATIVO,false,false,2,3,hash);
        assertThat(user.getAuthorities()).extracting(a->a.getAuthority()).containsExactly("ROLE_GERENTE");
        assertThat(user.isEnabled()).isTrue();assertThat(user.isAccountNonLocked()).isTrue();
        assertThat(user.toString()).isEqualTo("IDENTIDADE_PROTEGIDA");
        assertThat(new tools.jackson.databind.json.JsonMapper().writeValueAsString(user).contains(hash)).isFalse();
        var bytes=new java.io.ByteArrayOutputStream();
        try(var output=new java.io.ObjectOutputStream(bytes)){output.writeObject(user);}
        assertThat(new String(bytes.toByteArray(),java.nio.charset.StandardCharsets.ISO_8859_1).contains(hash)).isFalse();
        user.eraseCredentials();assertThat(user.getPassword()).isNull();
    }
    @Test void shouldRepresentDisabledAndQuarantinedStateWithoutGrantingAccess() {
        var user=new IdentidadeUserDetails(UUID.randomUUID(),UUID.randomUUID(),Papel.COLABORADOR,EstadoAtivacao.PENDENTE_ATIVACAO,SituacaoCadastral.INATIVO,true,true,0,0,null);
        assertThat(user.getAuthorities()).extracting(a->a.getAuthority()).containsExactly("ROLE_COLABORADOR");
        assertThat(user.isEnabled()).isFalse();assertThat(user.isAccountNonLocked()).isFalse();
    }
}
