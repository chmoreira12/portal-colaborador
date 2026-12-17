package br.com.portalcolaborador.colaborador.jwt;
import br.com.portalcolaborador.security.common.PerfilJwtUsuario;
import java.time.Clock;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.web.client.*;
import br.com.portalcolaborador.colaborador.identidade.IdentidadeProperties;
/** Material público em cache não representa autorização ou validade da sessão. */
public final class DecoderUsuarioRemoto implements JwtDecoder,AutoCloseable {
    private final java.net.http.HttpClient http;
    private final NimbusJwtDecoder decoder;
    public DecoderUsuarioRemoto(JwtUsuarioProperties config,IdentidadeProperties identidade,Clock clock) {
        http=java.net.http.HttpClient.newBuilder().connectTimeout(identidade.conexao()).followRedirects(java.net.http.HttpClient.Redirect.NEVER).build();
        var factory=new JdkClientHttpRequestFactory(http);factory.setReadTimeout(identidade.resposta());
        // API oficial Nimbus7.1.3 recebe RestOperations, não RestClient; uso restrito ao JWKS.
        var rest=new RestTemplate(factory);
        rest.getInterceptors().add((request,body,execution)->{
            if(!request.getURI().equals(config.jwksUri())){throw new RestClientException("DESTINO_JWKS_INVALIDO");}
            var response=execution.execute(request,body);
            if(response.getStatusCode().value()!=200){response.close();throw new RestClientException("JWKS_INDISPONIVEL");}return response;
        });
        decoder=NimbusJwtDecoder.withJwkSetUri(config.jwksUri().toString()).jwsAlgorithm(SignatureAlgorithm.RS256).restOperations(rest).build();
        PerfilJwtUsuario.configurar(decoder,config.emissor(),config.audiencia(),config.duracaoMaxima(),clock,config.kidsBloqueados());
    }
    @Override public Jwt decode(String value) {
        try{return decoder.decode(value);}
        catch(JwtException failure){
            for(Throwable cause=failure;cause!=null;cause=cause.getCause()){
                if(cause instanceof RestClientException || cause instanceof java.io.IOException || cause instanceof com.nimbusds.jose.RemoteKeySourceException){throw new ChavesPublicasIndisponiveisException();}
            }
            throw new BadJwtException("TOKEN_USUARIO_INVALIDO");
        }
    }
    @Override public void close(){http.close();}
}
