package br.com.portalcolaborador.colaborador.jwt;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/** Intercepta a fronteira de aplicação, não os fluxos internos de bootstrap ou Kafka. */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
public class ConfiguracaoMethodSecurity {
}
