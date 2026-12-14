package br.com.portalcolaborador.colaborador.bootstrap;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
@Service
public class AuditoriaBootstrap {
    private final JdbcTemplate jdbc;
    public AuditoriaBootstrap(JdbcTemplate jdbc){this.jdbc=jdbc;}
    @Transactional(propagation=Propagation.MANDATORY)
    public void sucesso(PedidoBootstrap pedido,ResultadoBootstrap resultado){inserir(pedido.operacao(),pedido.responsavel(),resultado.estado().name(),resultado.pessoa(),resultado.evento());}
    @Transactional(timeout=5)
    public void rejeicao(PedidoBootstrap pedido,BootstrapRejeitadoException.Codigo codigo){inserir(pedido==null?null:pedido.operacao(),pedido==null?null:pedido.responsavel(),codigo.name(),null,null);}
    private void inserir(UUID op,String responsavel,String resultado,UUID pessoa,UUID evento){jdbc.update("INSERT INTO auditoria_bootstrap(id,operacao_id,responsavel,resultado,pessoa_id,evento_id) VALUES (?,?,?,?,?,?)",UUID.randomUUID(),op,responsavel,resultado,pessoa,evento);}
}
