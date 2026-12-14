package br.com.portalcolaborador.identidade.autenticacao;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnoreType;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import br.com.portalcolaborador.identidade.conta.*;

@JsonIgnoreType
public final class IdentidadeUserDetails implements UserDetails, CredentialsContainer {
    private static final long serialVersionUID = 1L;
    private final UUID contaId, pessoaId;
    private final Papel papel;
    private final EstadoAtivacao ativacao;
    private final SituacaoCadastral situacao;
    private final boolean restrita, quarentena;
    private final long versaoConta, versaoCredencial;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private transient String hash;
    public IdentidadeUserDetails(UUID contaId, UUID pessoaId, Papel papel, EstadoAtivacao ativacao,
            SituacaoCadastral situacao, boolean restrita, boolean quarentena, long versaoConta, long versaoCredencial, String hash) {
        this.contaId=contaId;this.pessoaId=pessoaId;this.papel=papel;this.ativacao=ativacao;this.situacao=situacao;
        this.restrita=restrita;this.quarentena=quarentena;this.versaoConta=versaoConta;this.versaoCredencial=versaoCredencial;this.hash=hash;
    }
    public UUID contaId() { return contaId; }
    public UUID pessoaId() { return pessoaId; }
    public Papel papel() { return papel; }
    public long versaoConta() { return versaoConta; }
    public long versaoCredencial() { return versaoCredencial; }
    @Override public String getUsername() { return pessoaId.toString(); }
    @com.fasterxml.jackson.annotation.JsonIgnore
    @Override public String getPassword() { return hash; }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return List.of(new SimpleGrantedAuthority("ROLE_"+papel.name())); }
    @Override public boolean isEnabled() { return ativacao==EstadoAtivacao.ATIVA && situacao==SituacaoCadastral.ATIVO; }
    @Override public boolean isAccountNonLocked() { return !restrita && !quarentena; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public void eraseCredentials() { hash=null; }
    @Override public String toString() { return "IDENTIDADE_PROTEGIDA"; }
}
