package br.com.portalcolaborador.identidade.convite;
import java.util.*;
import org.springframework.test.context.*;
import org.springframework.core.env.MapPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;
public class ConfiguracaoTesteConvites implements ContextCustomizerFactory {
    public static final String CHAVE;
    static { byte[] value=new byte[32];new java.security.SecureRandom().nextBytes(value);CHAVE=Base64.getEncoder().encodeToString(value); }
    private static final ContextCustomizer CUSTOMIZER=(context,merged)->{
            var mailpit=new GenericContainer<>(DockerImageName.parse("axllent/mailpit:v1.34.1")).withExposedPorts(1025,8025);
            mailpit.start();
            java.nio.file.Path jwt;
            try { jwt=br.com.portalcolaborador.identidade.jwt.ChavesTeste.arquivo(java.nio.file.Path.of(System.getProperty("java.io.tmpdir")),List.of(br.com.portalcolaborador.identidade.jwt.ChavesTeste.rsa("teste",2048))); }
            catch(Exception invalid) { mailpit.close();throw new IllegalStateException("CHAVE_TESTE_INDISPONIVEL"); }
            var factory=(org.springframework.beans.factory.support.DefaultListableBeanFactory)context.getBeanFactory();
            factory.registerDisposableBean("chaveJwtTeste",()->{java.nio.file.Files.deleteIfExists(jwt);});
            context.getEnvironment().getPropertySources().addLast(new MapPropertySource("jwt-descartavel",Map.of(
                "portal.autenticacao.emissor","https://identity.example.com","portal.autenticacao.audiencia","portal-api",
                "portal.autenticacao.kid-ativo","teste","portal.autenticacao.arquivo-chaves",jwt.toString())));
            factory.registerSingleton("mailpitTeste",mailpit);factory.registerDisposableBean("mailpitTeste",mailpit::close);
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("smtp-descartavel",Map.of("spring.mail.host",mailpit.getHost(),"spring.mail.port",mailpit.getMappedPort(1025))));
            context.getEnvironment().getPropertySources().addLast(new MapPropertySource("convites-descartaveis",Map.of(
                "portal.convites.chave",CHAVE,"portal.convites.versao-chave","teste","portal.convites.origem","http://127.0.0.1:4200",
                "portal.convites.remetente","portal@example.com","portal.convites.local",true)));
        };
    @Override public ContextCustomizer createContextCustomizer(Class<?> testClass,List<ContextConfigurationAttributes> attributes) { return CUSTOMIZER; }
}
