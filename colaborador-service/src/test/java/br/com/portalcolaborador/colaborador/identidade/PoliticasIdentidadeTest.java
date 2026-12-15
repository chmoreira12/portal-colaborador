package br.com.portalcolaborador.colaborador.identidade;
import java.net.URI;
import java.time.Duration;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import static org.assertj.core.api.Assertions.*;
class PoliticasIdentidadeTest {
 private ResilienciaIdentidadeProperties resilience(Map<String,Object> v){return new ResilienciaIdentidadeProperties((int)v.getOrDefault("capacity",8),(Duration)v.getOrDefault("wait",Duration.ofMillis(50)),(int)v.getOrDefault("window",10),(int)v.getOrDefault("minimum",5),(float)v.getOrDefault("threshold",50f),(Duration)v.getOrDefault("open",Duration.ofSeconds(30)),(int)v.getOrDefault("half",2),(int)v.getOrDefault("attempts",2),(Duration)v.getOrDefault("delay",Duration.ofMillis(100)));}
 @Test void shouldRejectInvalidResilienceLimitsIncludingNonFiniteThresholds(){var cases=List.of(Map.of("capacity",0),Map.of("capacity",17),Map.of("wait",Duration.ofMillis(-1)),Map.of("wait",Duration.ofSeconds(2)),Map.of("window",1),Map.of("window",101),Map.of("minimum",1),Map.of("minimum",11),Map.of("threshold",Float.NaN),Map.of("threshold",Float.POSITIVE_INFINITY),Map.of("threshold",0f),Map.of("threshold",101f),Map.of("open",Duration.ZERO),Map.of("open",Duration.ofMillis(-1)),Map.of("open",Duration.ofMinutes(3)),Map.of("half",0),Map.of("half",11),Map.of("attempts",0),Map.of("attempts",3),Map.of("delay",Duration.ofMillis(-1)),Map.of("delay",Duration.ofSeconds(2)));
 for(var c:cases){assertThatThrownBy(()->resilience(new HashMap<>(c))).isInstanceOf(IllegalArgumentException.class).hasMessage("CONFIGURACAO_RESILIENCIA_INVALIDA");}
 assertThat(resilience(Map.of()).tentativas()).isEqualTo(2);
 }
 private IdentidadeProperties identity(Map<String,Object> v){return new IdentidadeProperties((URI)v.getOrDefault("base",URI.create("https://identity.example.com")),(URI)v.getOrDefault("token",URI.create("https://identity.example.com/oauth2/token")),(String)v.getOrDefault("client","colaborador-service"),(String)v.getOrDefault("secret","somente-fixture-sintetica-externa"),(boolean)v.getOrDefault("local",false),(Duration)v.getOrDefault("connect",Duration.ofMillis(300)),(Duration)v.getOrDefault("response",Duration.ofMillis(700)),(Duration)v.getOrDefault("tokenTimeout",Duration.ofSeconds(1)),(Duration)v.getOrDefault("budget",Duration.ofSeconds(3)),(Duration)v.getOrDefault("wait",Duration.ofMillis(200)),(Duration)v.getOrDefault("margin",Duration.ofSeconds(30)),(String)v.getOrDefault("scope","sessoes:validar"));}
 @Test void shouldRejectUnsafeDestinationsMissingCredentialsAndIncoherentTimeouts(){var cases=new ArrayList<Map<String,Object>>();
 cases.addAll(List.of(Map.of("client",""),Map.of("secret","short"),Map.of("secret","x".repeat(73)),Map.of("scope","identidade:sincronizar"),Map.of("base",URI.create("https://other.example.com")),Map.of("base",URI.create("https://identity.example.com/path")),Map.of("token",URI.create("https://identity.example.com/other")),Map.of("token",URI.create("https://user:secret@identity.example.com/oauth2/token")),Map.of("token",URI.create("https://identity.example.com/oauth2/token?x=1")),Map.of("token",URI.create("https://identity.example.com/oauth2/token#x")),Map.of("base",URI.create("http://identity.example.com")),Map.of("base",URI.create("relative")),Map.of("budget",Duration.ofSeconds(11)),Map.of("connect",Duration.ofSeconds(4)),Map.of("response",Duration.ofSeconds(4)),Map.of("tokenTimeout",Duration.ofSeconds(4)),Map.of("wait",Duration.ofSeconds(4)),Map.of("margin",Duration.ofMinutes(2)),Map.of("response",Duration.ZERO),Map.of("connect",Duration.ofMillis(-1))));
 for(String missing:List.of("base","token","client","secret","connect")){cases.add(Collections.singletonMap(missing,null));}
 for(var c:cases){assertThatThrownBy(()->identity(c).validar(new MockEnvironment())).isInstanceOf(IllegalArgumentException.class).hasMessage("CONFIGURACAO_IDENTIDADE_INVALIDA");}
 identity(Map.of()).validar(new MockEnvironment().withProperty("spring.profiles.active","prod"));
 }
}
