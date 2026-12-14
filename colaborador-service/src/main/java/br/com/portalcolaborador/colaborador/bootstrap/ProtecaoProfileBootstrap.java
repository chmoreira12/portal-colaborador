package br.com.portalcolaborador.colaborador.bootstrap;
import java.util.*;
import org.springframework.boot.*;
import org.springframework.boot.context.event.ApplicationContextInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.Ordered;
import org.springframework.core.env.*;
public class ProtecaoProfileBootstrap implements EnvironmentPostProcessor,Ordered {
    @Override public int getOrder() { return Ordered.LOWEST_PRECEDENCE; }
    @Override public void postProcessEnvironment(ConfigurableEnvironment env,SpringApplication application) {
        if(!Arrays.asList(env.getActiveProfiles()).contains("bootstrap")) {return;}
        if(env.getActiveProfiles().length!=1 || !"none".equalsIgnoreCase(env.getProperty("spring.main.web-application-type",""))
                || !"false".equalsIgnoreCase(env.getProperty("portal.outbox.scheduling-enabled",""))) { throw new IllegalStateException("BOOTSTRAP_PROFILE_INVALIDO"); }
        var cli=env.getPropertySources().get("commandLineArgs");
        if(cli instanceof EnumerablePropertySource<?> names) {
            for(var name:names.getPropertyNames()) { if(!Set.of("spring.profiles.active","spring.main.web-application-type").contains(name)) { throw new IllegalStateException("BOOTSTRAP_ARGUMENTO_INVALIDO"); } }
        }
        application.setWebApplicationType(WebApplicationType.NONE);
    }
    public static class Contexto implements ApplicationListener<ApplicationContextInitializedEvent>,Ordered {
        @Override public int getOrder() { return Ordered.HIGHEST_PRECEDENCE; }
        @Override public void onApplicationEvent(ApplicationContextInitializedEvent event) {
            var context=event.getApplicationContext();
            if(Arrays.asList(context.getEnvironment().getActiveProfiles()).contains("bootstrap")
                    && context instanceof org.springframework.boot.web.server.context.WebServerApplicationContext) {
                throw new IllegalStateException("BOOTSTRAP_CONTEXTO_WEB_PROIBIDO");
            }
        }
    }
}
