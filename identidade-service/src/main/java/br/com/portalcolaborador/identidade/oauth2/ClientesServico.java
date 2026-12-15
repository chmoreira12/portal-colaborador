package br.com.portalcolaborador.identidade.oauth2;

import java.time.Duration;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.server.authorization.client.*;
import org.springframework.security.oauth2.server.authorization.settings.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Registro interno: provisionamento exige autorização operacional externa; nenhum endpoint é criado. */
@Repository
@Transactional(timeout=5)
public class ClientesServico implements RegisteredClientRepository {
    public static final String REVISAO="portal.client.revision";
    private static final Set<String> SCOPES=Set.of("sessoes:validar","reautenticacoes:consumir","identidade:sincronizar");
    private static final String HASH="\\{bcrypt}\\$2[aby]\\$1[0-4]\\$[./A-Za-z0-9]{53}";
    private final JdbcRegisteredClientRepository delegate;
    private final JdbcTemplate jdbc;
    private final org.springframework.jdbc.core.RowMapper<RegisteredClient> mapper=new JdbcRegisteredClientRepository.JsonMapperRegisteredClientRowMapper();
    public ClientesServico(JdbcTemplate jdbc) {
        this.jdbc=jdbc;
        this.delegate=new JdbcRegisteredClientRepository(jdbc);
    }
    @Override public void save(RegisteredClient client) {
        if(client==null) {throw invalida();}
        var settings=new HashMap<>(client.getClientSettings().getSettings());settings.remove(REVISAO);
        client=RegisteredClient.from(client).clientSettings(ClientSettings.withSettings(settings).build()).build();
        validar(client);
        var existing=delegate.findById(client.getId());
        if(existing!=null && !existing.getClientId().equals(client.getClientId())) {throw invalida();}
        delegate.save(client); // SQL e serialização oficiais; novo registro permanece bloqueado por default no banco.
    }
    @Override @Transactional(readOnly=true,timeout=5)
    public RegisteredClient findById(String id) {
        return buscar("SELECT * FROM oauth2_registered_client WHERE id=? AND habilitado",id);
    }
    @Override @Transactional(readOnly=true,timeout=5)
    public RegisteredClient findByClientId(String clientId) {
        return buscar("SELECT * FROM oauth2_registered_client WHERE client_id=? AND habilitado",clientId);
    }
    public void definirHabilitado(UUID id,boolean habilitado) {
        if(id==null || jdbc.update("UPDATE oauth2_registered_client SET habilitado=? WHERE id=?",habilitado,id.toString())!=1) {
            throw new IllegalArgumentException("CLIENTE_OAUTH2_NAO_ENCONTRADO");
        }
    }
    private RegisteredClient buscar(String sql,String valor) {
        if(valor==null) {return null;}
        var found=jdbc.query(sql,(rs,row)->{
            var c=mapper.mapRow(rs,row);
            return RegisteredClient.from(c).clientSettings(ClientSettings.withSettings(c.getClientSettings().getSettings())
                .setting(REVISAO,rs.getLong("revisao")).build()).build();
        },valor);
        if(found.isEmpty()) {return null;}
        var client=found.getFirst();validar(client);return client;
    }
    private static void validar(RegisteredClient c) {
        if(c==null || !c.getId().matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")
            || !c.getClientId().matches("[a-z][a-z0-9-]{0,99}") || c.getClientSecret()==null || !c.getClientSecret().matches(HASH)
            || !c.getClientAuthenticationMethods().equals(Set.of(ClientAuthenticationMethod.CLIENT_SECRET_BASIC))
            || !c.getAuthorizationGrantTypes().equals(Set.of(AuthorizationGrantType.CLIENT_CREDENTIALS))
            || c.getScopes().isEmpty() || !SCOPES.containsAll(c.getScopes())
            || !c.getRedirectUris().isEmpty() || !c.getPostLogoutRedirectUris().isEmpty()) {throw invalida();}
        validarSettings(c);
    }
    private static void validarSettings(RegisteredClient c) {
        var ttl=c.getTokenSettings().getAccessTokenTimeToLive();

        if(ttl.compareTo(Duration.ofSeconds(1))<0 || ttl.compareTo(Duration.ofMinutes(5))>0 || ttl.getNano()!=0
            || !c.getTokenSettings().getSettings().keySet().equals(TokenSettings.builder().build().getSettings().keySet())
            || !OAuth2TokenFormat.SELF_CONTAINED.equals(c.getTokenSettings().getAccessTokenFormat()) || !chavesConfiguracaoValidas(c.getClientSettings())
            || c.getClientSettings().isRequireAuthorizationConsent()) {throw invalida();}
    }
    private static boolean chavesConfiguracaoValidas(ClientSettings settings) {
        var keys=new HashSet<>(settings.getSettings().keySet());keys.remove(REVISAO);
        return keys.equals(ClientSettings.builder().build().getSettings().keySet());
    }
    private static IllegalArgumentException invalida() {return new IllegalArgumentException("CONFIGURACAO_CLIENTE_OAUTH2_INVALIDA");}
}
