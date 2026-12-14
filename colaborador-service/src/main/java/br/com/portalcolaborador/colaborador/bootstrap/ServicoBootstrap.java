package br.com.portalcolaborador.colaborador.bootstrap;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import br.com.portalcolaborador.colaborador.idempotencia.EntradaCanonica;
import br.com.portalcolaborador.colaborador.pessoa.exception.*;
@Service
public class ServicoBootstrap {
    private final Validator validator;private final EntradaCanonica canonica;private final TransacaoBootstrap transacao;private final AuditoriaBootstrap auditoria;
    public ServicoBootstrap(Validator validator,EntradaCanonica canonica,TransacaoBootstrap transacao,AuditoriaBootstrap auditoria){this.validator=validator;this.canonica=canonica;this.transacao=transacao;this.auditoria=auditoria;}
    @Transactional(propagation=Propagation.NEVER)
    public ResultadoBootstrap executar(PedidoBootstrap pedido){
        try{
            if(pedido==null || !validator.validate(pedido.dados()).isEmpty()){throw new BootstrapRejeitadoException(BootstrapRejeitadoException.Codigo.CONFIGURACAO_INVALIDA);}
            return transacao.executar(pedido,pedido.assinatura(canonica.bytes(pedido.dados(),null)));
        }catch(RuntimeException ex){
            var code=codigo(ex);try{auditoria.rejeicao(pedido,code);}catch(RuntimeException unavailable){org.slf4j.LoggerFactory.getLogger(ServicoBootstrap.class).warn("BOOTSTRAP_AUDITORIA_INDISPONIVEL");}
            throw new BootstrapRejeitadoException(code);
        }
    }
    private BootstrapRejeitadoException.Codigo codigo(RuntimeException ex){
        if(ex instanceof BootstrapRejeitadoException rejected){return rejected.codigo();}
        if(ex instanceof br.com.portalcolaborador.colaborador.outbox.EmailIncompativelException || ex instanceof DadosPessoaDuplicadosException || ex instanceof DominioCorporativoInvalidoException || ex instanceof SetorInativoException || ex instanceof br.com.portalcolaborador.colaborador.setor.exception.SetorNaoEncontradoException || ex instanceof jakarta.validation.ConstraintViolationException){return BootstrapRejeitadoException.Codigo.CONFIGURACAO_INVALIDA;}
        return BootstrapRejeitadoException.Codigo.FALHA_INFRAESTRUTURA;
    }
}
