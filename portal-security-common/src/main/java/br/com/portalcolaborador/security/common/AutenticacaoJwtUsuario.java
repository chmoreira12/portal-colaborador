package br.com.portalcolaborador.security.common;
import java.util.function.Consumer;
import org.springframework.security.authentication.*;
import org.springframework.security.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;
/** Fachada do provider nativo: nenhuma escrita em SecurityContext ou cache de autenticação. */
public final class AutenticacaoJwtUsuario {
    private final AuthenticationManager manager;
    public AutenticacaoJwtUsuario(JwtDecoder decoder,Consumer<Jwt> verificacao) {
        var provider=new JwtAuthenticationProvider(decoder);provider.setJwtAuthenticationConverter(converter(verificacao));
        manager=new ProviderManager(provider);
    }
    public static JwtAuthenticationConverter converter(Consumer<Jwt> verificacao) {
        var roles=PerfilJwtUsuario.authorities();var result=new JwtAuthenticationConverter();
        result.setJwtGrantedAuthoritiesConverter(jwt->{verificacao.accept(jwt);return roles.convert(jwt).getAuthorities();});return result;
    }
    public Authentication authenticate(Authentication request) {
        if(TransactionSynchronizationManager.isActualTransactionActive()){throw new VerificacaoUsuarioIndisponivelException(VerificacaoUsuarioIndisponivelException.Motivo.TRANSACAO_LOCAL);}
        try{return manager.authenticate(request);}
        catch(SessaoUsuarioInvalidaException invalid){throw new SessaoUsuarioInvalidaException();}
        catch(VerificacaoUsuarioIndisponivelException unavailable){throw unavailable;}
        catch(AuthenticationServiceException unavailable){
            for(Throwable cause=unavailable;cause!=null;cause=cause.getCause()){if(cause instanceof JwtException){throw new VerificacaoUsuarioIndisponivelException(VerificacaoUsuarioIndisponivelException.Motivo.MATERIAL_CRIPTOGRAFICO);}}
            throw new VerificacaoUsuarioIndisponivelException(VerificacaoUsuarioIndisponivelException.Motivo.INTERNA);
        }
        catch(AuthenticationException invalid){throw new InvalidBearerTokenException("AUTENTICACAO_INVALIDA");}
        catch(RuntimeException unavailable){throw new VerificacaoUsuarioIndisponivelException(VerificacaoUsuarioIndisponivelException.Motivo.INTERNA);}
    }
}
