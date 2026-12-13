package br.com.portalcolaborador.identidade.recuperacao;
import java.util.*;
import org.springframework.boot.*;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
@Component @Profile("recuperacao")
public class RecuperacaoCli implements ApplicationRunner,ExitCodeGenerator {
    private final RecuperacaoOperacional service;private final Environment env;private int code;
    public RecuperacaoCli(RecuperacaoOperacional service,Environment env) { this.service=service;this.env=env; }
    @Override public void run(ApplicationArguments args) {
        if(!Arrays.equals(env.getActiveProfiles(),new String[]{"recuperacao"})) { throw new IllegalStateException("PROFILE_RECUPERACAO_EXCLUSIVO"); }
        var pedido=new PedidoRecuperacao(UUID.fromString(option(args,"operacao-id")),option(args,"responsavel"),PedidoRecuperacao.Motivo.valueOf(option(args,"motivo")));
        var action=option(args,"alvo");String result;
        if("pessoa".equals(action)) { result=service.pessoa(UUID.fromString(option(args,"pessoa-id")),pedido); }
        else if("particao".equals(action)) { result=service.particao(Integer.parseInt(option(args,"particao")),pedido); }
        else { throw new IllegalArgumentException("ALVO_RECUPERACAO_INVALIDO"); }
        code=Set.of("CONCLUIDA","SEM_PENDENCIAS").contains(result)?0:2;
        org.slf4j.LoggerFactory.getLogger(RecuperacaoCli.class).info("RECUPERACAO_KAFKA resultado={}",result);
    }
    private String option(ApplicationArguments args,String name) {
        var values=args.getOptionValues(name);if(values==null || values.size()!=1) { throw new IllegalArgumentException("PARAMETROS_RECUPERACAO_INVALIDOS"); }
        return values.getFirst();
    }
    @Override public int getExitCode() { return code; }
}
