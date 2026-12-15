package br.com.portalcolaborador.identidade.oauth2;

import java.time.Duration;
import java.util.*;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.settings.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ClientesServicoTest {
    @Test void shouldRejectIncompatibleConfigurationsBeforeAnyDatabaseAccess() {
        var jdbc=mock(JdbcTemplate.class);var repo=new ClientesServico(jdbc);
        List<UnaryOperator<RegisteredClient.Builder>> changes=List.of(
            b->b.clientSecret("valor-sintetico-nao-codificado"),
            b->b.clientSecret("{noop}valor-sintetico"),
            b->b.authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN),
            b->b.authorizationGrantType(new AuthorizationGrantType("password")),
            b->b.clientAuthenticationMethods(v->{v.clear();v.add(ClientAuthenticationMethod.CLIENT_SECRET_POST);}),
            b->b.scope("*"),b->b.clientId("CLIENTE_INVALIDO"),b->b.id("nao-uuid"),
            b->b.redirectUri("https://client.example.com/callback"),
            b->b.tokenSettings(TokenSettings.builder().accessTokenTimeToLive(Duration.ofMinutes(6)).build()),
            b->b.tokenSettings(TokenSettings.builder().accessTokenFormat(OAuth2TokenFormat.REFERENCE).build()),
            b->b.clientSettings(ClientSettings.builder().setting("chave.nao.autorizada",true).build()));
        for(var change:changes) {
            var client=change.apply(base()).build();
            assertThatThrownBy(()->repo.save(client)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("CONFIGURACAO_CLIENTE_OAUTH2_INVALIDA");
        }
        verifyNoInteractions(jdbc);
    }
    private RegisteredClient.Builder base() {
        // Formato fictício para testar rejeições; nunca usado em autenticação ou persistência.
        return RegisteredClient.withId(UUID.randomUUID().toString()).clientId("cliente-teste")
            .clientSecret("{bcrypt}$2a$12$"+"a".repeat(53)).clientName("Cliente de teste")
            .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
            .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS).scope("sessoes:validar");
    }
}
