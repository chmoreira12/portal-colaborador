package br.com.portalcolaborador.identidade.autenticacao;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.cache.NullUserCache;
import org.springframework.security.crypto.password.PasswordEncoder;
import br.com.portalcolaborador.identidade.convite.Senhas;

@Configuration(proxyBeanMethods=false)
public class ConfiguracaoAutenticacao {
    @Bean PasswordEncoder passwordEncoder(Senhas senhas) { return senhas.encoderAutenticacao(); }
    @Bean public AuthenticationManager authenticationManager(UserDetailsService users,PasswordEncoder encoder) {
        var provider=new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        provider.setHideUserNotFoundExceptions(true);
        provider.setAlwaysPerformAdditionalChecksOnUser(true);
        provider.setUserCache(new NullUserCache());
        var manager=new ProviderManager(provider);
        manager.setEraseCredentialsAfterAuthentication(true);
        return manager;
    }
}
