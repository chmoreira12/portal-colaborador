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
        var pedido=new PedidoRecuperacao(uuid(args,"operacao-id"),option(args,"responsavel"),motivo(args));
        var action=option(args,"alvo");String result;
        if("pessoa".equals(action)) { result=service.pessoa(uuid(args,"pessoa-id"),pedido); }
        else if("particao".equals(action)) { result=service.particao(particao(args),pedido); }
        else { throw new IllegalArgumentException("ALVO_RECUPERACAO_INVALIDO"); }
        code=Set.of("CONCLUIDA","SEM_PENDENCIAS").contains(result)?0:2;
        org.slf4j.LoggerFactory.getLogger(RecuperacaoCli.class).info("RECUPERACAO_KAFKA resultado={}",result);
    }
    private UUID uuid(ApplicationArguments args,String name) {
        var id=br.com.portalcolaborador.identidade.quarentena.MaterialEvento.uuid(option(args,name));
        if(id==null) { throw new IllegalArgumentException("PARAMETROS_RECUPERACAO_INVALIDOS"); }return id;
    }
    private PedidoRecuperacao.Motivo motivo(ApplicationArguments args) {
        var value=option(args,"motivo");
        return Arrays.stream(PedidoRecuperacao.Motivo.values()).filter(m->m.name().equals(value)).findFirst()
            .orElseThrow(()->new IllegalArgumentException("PARAMETROS_RECUPERACAO_INVALIDOS"));
    }
    private int particao(ApplicationArguments args) {
        var value=option(args,"particao");if(!value.matches("[0-2]")) { throw new IllegalArgumentException("PARAMETROS_RECUPERACAO_INVALIDOS"); }
        return value.charAt(0)-'0';
    }
    private String option(ApplicationArguments args,String name) {
        var values=args.getOptionValues(name);if(values==null || values.size()!=1) { throw new IllegalArgumentException("PARAMETROS_RECUPERACAO_INVALIDOS"); }
        return values.getFirst();
    }
    @Override public int getExitCode() { return code; }
}
