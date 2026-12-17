package br.com.portalcolaborador.identidade.jwt;

import br.com.portalcolaborador.identidade.interno.ProblemasInternos;
import br.com.portalcolaborador.security.common.SegurancaUsuarioHttp.EscritorProblema;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** Adaptador local para a cadeia compartilhada; mantém o contrato de erro do serviço. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Import(br.com.portalcolaborador.security.common.SegurancaUsuarioHttp.class)
public class SegurancaUsuarioHttp {
    @Bean
    EscritorProblema escritorProblemaUsuario() {
        return ProblemasInternos::enviar;
    }
}
