package br.com.portalcolaborador.colaborador.bootstrap;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import br.com.portalcolaborador.colaborador.application.CadastrosComOutbox;
@Service
public class TransacaoBootstrap {
    private final ControleBootstrap controle;private final JdbcTemplate jdbc;private final CadastrosComOutbox cadastros;private final AuditoriaBootstrap auditoria;
    public TransacaoBootstrap(ControleBootstrap controle,JdbcTemplate jdbc,CadastrosComOutbox cadastros,AuditoriaBootstrap auditoria){this.controle=controle;this.jdbc=jdbc;this.cadastros=cadastros;this.auditoria=auditoria;}
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=20)
    public ResultadoBootstrap executar(PedidoBootstrap pedido,byte[] assinatura){
        var estado=controle.bloquear();
        if("INICIALIZADO".equals(estado.estado())){return replay(pedido,assinatura,estado);}
        if(Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM pessoas WHERE papel='GERENTE')",Boolean.class))){throw new BootstrapRejeitadoException(BootstrapRejeitadoException.Codigo.GERENTE_PREEXISTENTE);}
        var cadastro=cadastros.cadastrarGerente(pedido.dados());
        controle.concluir(pedido.operacao(),cadastro.resposta().id(),cadastro.evento(),pedido.responsavel(),pedido.versao(),assinatura);
        var resultado=new ResultadoBootstrap(ResultadoBootstrap.Estado.CONCLUIDO,pedido.operacao(),cadastro.resposta().id(),cadastro.evento());auditoria.sucesso(pedido,resultado);return resultado;
    }
    private ResultadoBootstrap replay(PedidoBootstrap p,byte[] assinatura,ControleBootstrap.Estado estado){
        if(!p.operacao().equals(estado.operacao())){throw new BootstrapRejeitadoException(BootstrapRejeitadoException.Codigo.ORGANIZACAO_INICIALIZADA);}
        if(!p.responsavel().equals(estado.responsavel()) || !p.versao().equals(estado.versao()) || !MessageDigest.isEqual(assinatura,HexFormat.of().parseHex(estado.impressao()))){throw new BootstrapRejeitadoException(BootstrapRejeitadoException.Codigo.OPERACAO_DIVERGENTE);}
        var result=new ResultadoBootstrap(ResultadoBootstrap.Estado.REPLAY,p.operacao(),estado.pessoa(),estado.evento());auditoria.sucesso(p,result);return result;
    }
}
