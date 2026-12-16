package br.com.portalcolaborador.colaborador.jwt;
import br.com.portalcolaborador.security.common.VerificacaoUsuarioIndisponivelException;
import br.com.portalcolaborador.security.common.SessaoUsuarioInvalidaException;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.jwt.Jwt;
import br.com.portalcolaborador.colaborador.identidade.*;
@Component @Profile("!bootstrap")
public class VerificacaoSessaoUsuario {
    private final ValidadorSessaoInterna consulta;
    public VerificacaoSessaoUsuario(ValidadorSessaoInterna consulta){this.consulta=consulta;}
    public void verificar(Jwt jwt){
        var entrada=new ValidacaoSessao.Entrada(UUID.fromString(jwt.getSubject()),UUID.fromString(jwt.getClaimAsString("sid")),jwt.getClaimAsStringList("roles").getFirst(),UUID.fromString(jwt.getId()));
        boolean valida;
        try{valida=consulta.validar(entrada);}
        catch(IdentidadeIndisponivelException unavailable){throw new VerificacaoUsuarioIndisponivelException(VerificacaoUsuarioIndisponivelException.Motivo.valueOf(unavailable.motivo().name()));}
        catch(RuntimeException unavailable){throw new VerificacaoUsuarioIndisponivelException(VerificacaoUsuarioIndisponivelException.Motivo.INTERNA);}
        if(!valida){throw new SessaoUsuarioInvalidaException();}
    }
}
