package br.com.portalcolaborador.identidade.oauth2;

import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.server.authorization.InMemoryOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.authentication.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

/** Autentica o cliente e valida o pedido; não executa grant nem emite tokens. */
@Service
@Transactional(propagation=Propagation.NEVER)
public class AutenticacaoClientes {
    private final ProviderManager manager;
    private final OAuth2ClientCredentialsAuthenticationValidator validator=new OAuth2ClientCredentialsAuthenticationValidator();
    public AutenticacaoClientes(ClientesServico clientes,PasswordEncoder encoder) {
        // Dependência estrutural nativa do verificador PKCE, inalcançável no perfil Basic/CC sem parâmetros extras.
        // Não é bean, armazenamento de tokens ou fonte de verdade da aplicação.
        var provider=new ClientSecretAuthenticationProvider(clientes,new InMemoryOAuth2AuthorizationService());
        provider.setPasswordEncoder(new PasswordEncoder() {
            @Override public String encode(CharSequence raw) {throw new UnsupportedOperationException("REHASH_CLIENTE_NAO_AUTORIZADO");}
            @Override public boolean matches(CharSequence raw,String encoded) {return encoder.matches(raw,encoded);}
            @Override public boolean upgradeEncoding(String encoded) {return false;}
        });
        manager=new ProviderManager(provider);manager.setEraseCredentialsAfterAuthentication(true);
    }
    public IdentidadeCliente autenticar(String clientId,char[] secret,ClientAuthenticationMethod metodo,String grant,Set<String> scopes) {
        validarEntrada(clientId,secret,metodo,grant);
        if(scopes!=null && (scopes.size()>3 || scopes.stream().anyMatch(s->s==null || s.isBlank() || s.length()>64))) {throw erro("invalid_scope");}
        var requested=scopes==null?Set.<String>of():Set.copyOf(scopes);
        char[] copia=secret.clone();OAuth2ClientAuthenticationToken request=null;Authentication authenticated=null;
        try {
            request=new OAuth2ClientAuthenticationToken(clientId,metodo,CharBuffer.wrap(copia),Map.of());
            authenticated=manager.authenticate(request);
            if(!(authenticated instanceof OAuth2ClientAuthenticationToken client) || !client.isAuthenticated()) {throw erro("invalid_client");}
            var registered=client.getRegisteredClient();
            if(!registered.getAuthorizationGrantTypes().equals(Set.of(AuthorizationGrantType.CLIENT_CREDENTIALS))) {throw erro("unauthorized_client");}
            var authorization=new OAuth2ClientCredentialsAuthenticationToken(client,requested,Map.of());
            validator.accept(OAuth2ClientCredentialsAuthenticationContext.with(authorization).registeredClient(registered).build());
            return new IdentidadeCliente(UUID.fromString(registered.getId()),registered.getClientId(),requested.isEmpty()?registered.getScopes():requested);
        } catch(OAuth2AuthenticationException rejected) {throw erro(rejected.getError().getErrorCode());}
        catch(RuntimeException unavailable) {throw erro("server_error");}
        finally {
            Arrays.fill(copia,'\0');if(request!=null){request.eraseCredentials();}
            if(authenticated instanceof org.springframework.security.core.CredentialsContainer container){container.eraseCredentials();}
        }
    }
    org.springframework.security.core.Authentication autenticarEndpoint(org.springframework.security.core.Authentication input) {
        if(!(input instanceof OAuth2ClientAuthenticationToken token) || !ClientAuthenticationMethod.CLIENT_SECRET_BASIC.equals(token.getClientAuthenticationMethod())) {throw erro("invalid_client");}
        if(!token.getAdditionalParameters().isEmpty()) {throw erro("unsupported_grant_type");}
        char[] checked=token.getCredentials()==null?null:token.getCredentials().toString().toCharArray();
        try {validarEntrada(token.getPrincipal().toString(),checked,token.getClientAuthenticationMethod(),"client_credentials");}
        finally {if(checked!=null){Arrays.fill(checked,'\0');}}
        try {return manager.authenticate(input);}
        catch(OAuth2AuthenticationException rejected) {throw erro(rejected.getError().getErrorCode());}
        catch(RuntimeException unavailable) {throw erro("server_error");}
    }
    private static void validarEntrada(String id,char[] secret,ClientAuthenticationMethod metodo,String grant) {
        if(!ClientAuthenticationMethod.CLIENT_SECRET_BASIC.equals(metodo) || id==null || !id.matches("[a-z][a-z0-9-]{0,99}")
            || secret==null || secret.length==0 || secret.length>72) {throw erro("invalid_client");}
        if(!"client_credentials".equals(grant)) {throw erro("unsupported_grant_type");}
        java.nio.ByteBuffer bytes=null;
        try {
            bytes=StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap(secret));
            if(bytes.remaining()>72) {throw erro("invalid_client");}
        } catch(java.nio.charset.CharacterCodingException invalid) {throw erro("invalid_client");}
        finally {if(bytes!=null && bytes.hasArray()){Arrays.fill(bytes.array(),(byte)0);}}
    }
    private static OAuth2AuthenticationException erro(String code) {
        // Nenhuma descrição/cause originária do provider, JDBC ou input atravessa a fronteira.
        String safe=Set.of("invalid_client","invalid_scope","unsupported_grant_type","unauthorized_client").contains(code)?code:"server_error";
        return new OAuth2AuthenticationException(new OAuth2Error(safe,"AUTENTICACAO_CLIENTE_REJEITADA",null));
    }
}
