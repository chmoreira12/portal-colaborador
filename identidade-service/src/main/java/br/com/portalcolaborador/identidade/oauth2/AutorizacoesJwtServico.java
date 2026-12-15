package br.com.portalcolaborador.identidade.oauth2;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.server.authorization.*;
/** Perfil JWT/CC sem repositório de Bearers. Invalidação autoritativa é a revisão PostgreSQL do cliente. */
public final class AutorizacoesJwtServico implements OAuth2AuthorizationService {
    @Override public void save(OAuth2Authorization authorization) {
        if(!AuthorizationGrantType.CLIENT_CREDENTIALS.equals(authorization.getAuthorizationGrantType()) || authorization.getAccessToken()==null || authorization.getRefreshToken()!=null) {
            throw new IllegalArgumentException("AUTORIZACAO_SERVICO_INVALIDA");
        }
        // Deliberadamente sem armazenar token, em disco ou memória. Apenas JWT autocontido é suportado.
    }
    @Override public void remove(OAuth2Authorization authorization) {throw new UnsupportedOperationException("REVOGACAO_EXIGE_REVISAO_CLIENTE");}
    @Override public OAuth2Authorization findById(String id) {return null;}
    @Override public OAuth2Authorization findByToken(String token,OAuth2TokenType type) {return null;}
}
