package br.com.portalcolaborador.identidade.convite;
import java.util.*;
import org.springframework.test.context.*;
import org.springframework.core.env.MapPropertySource;
public class ConfiguracaoTesteConvites implements ContextCustomizerFactory {
    public static final String CHAVE;
    static { byte[] value=new byte[32];new java.security.SecureRandom().nextBytes(value);CHAVE=Base64.getEncoder().encodeToString(value); }
    @Override public ContextCustomizer createContextCustomizer(Class<?> testClass,List<ContextConfigurationAttributes> attributes) {
        return (context,merged)->context.getEnvironment().getPropertySources().addLast(new MapPropertySource("convites-descartaveis",Map.of(
            "portal.convites.chave",CHAVE,"portal.convites.versao-chave","teste","portal.convites.origem","http://127.0.0.1:4200",
            "portal.convites.remetente","portal@example.com","portal.convites.local",true,"spring.mail.host","127.0.0.1","spring.mail.port",9)));
    }
}
