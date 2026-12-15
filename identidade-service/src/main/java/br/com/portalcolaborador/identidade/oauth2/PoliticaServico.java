package br.com.portalcolaborador.identidade.oauth2;
import org.springframework.boot.context.properties.ConfigurationProperties;
@ConfigurationProperties("portal.oauth2")
public record PoliticaServico(String audienciaInterna,String clienteValidacao) {
    public PoliticaServico {
        audienciaInterna=audienciaInterna==null?"portal-internal":audienciaInterna;
        clienteValidacao=clienteValidacao==null?"colaborador-service":clienteValidacao;
        if(!audienciaInterna.matches("[a-zA-Z0-9][a-zA-Z0-9:/._-]{0,199}") || !clienteValidacao.matches("[a-z][a-z0-9-]{0,99}")) {throw new IllegalArgumentException("CONFIGURACAO_SERVICO_INVALIDA");}
    }
}
