package br.com.portalcolaborador.identidade.jwt;
import br.com.portalcolaborador.security.common.VerificacaoUsuarioIndisponivelException;
import br.com.portalcolaborador.security.common.SessaoUsuarioInvalidaException;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.security.oauth2.jwt.Jwt;
import br.com.portalcolaborador.identidade.sessao.ConsultaSessaoUsuario;
import br.com.portalcolaborador.identidade.conta.Papel;
import br.com.portalcolaborador.identidade.autenticacao.AutenticacaoIndisponivelException;
@Component
public class VerificacaoSessaoUsuario {
    private final ConsultaSessaoUsuario consulta;
    public VerificacaoSessaoUsuario(ConsultaSessaoUsuario consulta){this.consulta=consulta;}
    public void verificar(Jwt jwt){
        boolean valida;
        try{valida=consulta.validar(UUID.fromString(jwt.getSubject()),UUID.fromString(jwt.getClaimAsString("sid")),Papel.valueOf(jwt.getClaimAsStringList("roles").getFirst()));}
        catch(AutenticacaoIndisponivelException unavailable){throw new VerificacaoUsuarioIndisponivelException(VerificacaoUsuarioIndisponivelException.Motivo.PERSISTENCIA);}
        catch(RuntimeException unavailable){throw new VerificacaoUsuarioIndisponivelException(VerificacaoUsuarioIndisponivelException.Motivo.INTERNA);}
        if(!valida){throw new SessaoUsuarioInvalidaException();}
    }
}
