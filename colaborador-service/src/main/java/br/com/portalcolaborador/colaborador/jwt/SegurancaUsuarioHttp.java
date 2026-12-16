package br.com.portalcolaborador.colaborador.jwt;

import br.com.portalcolaborador.colaborador.exception.ProblemasHttp;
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
        return ProblemasHttp::enviar;
    }
}
