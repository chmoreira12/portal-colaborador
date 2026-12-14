package br.com.portalcolaborador.identidade.recuperacao;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import br.com.portalcolaborador.identidade.conta.ProtecaoPessoa;
import br.com.portalcolaborador.identidade.provisionamento.ProvisionamentoContas;
import br.com.portalcolaborador.identidade.quarentena.*;
@Service
public class TransacaoRecuperacao {
    private final br.com.portalcolaborador.identidade.convite.EmissorConvites convites;
    private final br.com.portalcolaborador.identidade.continuidade.ControleAdministrativo controle;
    private final JdbcTemplate jdbc;private final ProtecaoPessoa protecao;private final ProvisionamentoContas provisionamento;
    private final QuarentenaStore store;private final AuditoriaRecuperacao auditoria;
    public TransacaoRecuperacao(JdbcTemplate jdbc,ProtecaoPessoa protecao,ProvisionamentoContas provisionamento,QuarentenaStore store,AuditoriaRecuperacao auditoria,br.com.portalcolaborador.identidade.convite.EmissorConvites convites,br.com.portalcolaborador.identidade.continuidade.ControleAdministrativo controle) {
        this.controle=controle;this.convites=convites;this.jdbc=jdbc;this.protecao=protecao;this.provisionamento=provisionamento;this.store=store;this.auditoria=auditoria;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=30)
    public String pessoa(UUID pessoa,PedidoRecuperacao pedido) {
        controle.bloquear();protecao.bloquear(pessoa);String recurso="pessoas/"+pessoa;
        var previous=auditoria.iniciar(pedido,recurso);if(previous!=null) { return previous; }
        var states=jdbc.queryForList("SELECT estado FROM quarentenas_pessoa WHERE pessoa_id=?",String.class,pessoa);
        if(states.isEmpty()) { throw new RecuperacaoRejeitadaException(RecuperacaoRejeitadaException.Codigo.QUARENTENA_INEXISTENTE); }
        if("RESOLVIDA".equals(states.getFirst())) { return auditoria.finalizar(pedido,recurso,"SEM_PENDENCIAS"); }
        jdbc.update("UPDATE quarentenas_pessoa SET estado='RECUPERANDO' WHERE pessoa_id=?",pessoa);
        var ids=jdbc.queryForList("SELECT id FROM ocorrencias_kafka WHERE pessoa_id=? AND estado='PENDENTE' ORDER BY particao,offset_origem LIMIT 100",UUID.class,pessoa);
        Long partitions=jdbc.queryForObject("SELECT count(DISTINCT particao) FROM ocorrencias_kafka WHERE pessoa_id=? AND estado='PENDENTE'",Long.class,pessoa);
        if(ids.isEmpty() || partitions==null || partitions>1) { throw new RecuperacaoRejeitadaException(RecuperacaoRejeitadaException.Codigo.ORDEM_NAO_RECONCILIAVEL); }
        for(var id:ids) {
            var e=store.buscar(id);
            if(e.payload()==null) { throw new RecuperacaoRejeitadaException(RecuperacaoRejeitadaException.Codigo.MATERIAL_INDISPONIVEL); }
            if("ORIGEM".equals(e.origem()) && !"CONFIRMADA".equals(e.dlt())) { throw new RecuperacaoRejeitadaException(RecuperacaoRejeitadaException.Codigo.DLT_NAO_CONFIRMADA); }
            // Mesmo schema, chave, eventId, Inbox e regras de Conta. A âncora permanece bloqueada.
            provisionamento.processarKafka(e.pessoaId().toString(),e.payload());
            jdbc.update("UPDATE ocorrencias_kafka SET estado='PROCESSADO',resolvida_em=statement_timestamp() WHERE id=?",id);
        }
        boolean pending=Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM ocorrencias_kafka WHERE pessoa_id=? AND estado='PENDENTE')",Boolean.class,pessoa));
        jdbc.update("UPDATE quarentenas_pessoa SET estado=?,encerrada_em=CASE WHEN ? THEN NULL ELSE statement_timestamp() END WHERE pessoa_id=?",
            pending?"ABERTA":"RESOLVIDA",pending,pessoa);
        if(!pending) { convites.iniciar(pessoa); }
        return auditoria.finalizar(pedido,recurso,pending?"PARCIAL":"CONCLUIDA");
    }
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=10)
    public String particao(int partition,long offset,PedidoRecuperacao pedido) {
        String recurso="particoes/"+QuarentenaStore.TOPIC+"/"+partition;
        var previous=auditoria.iniciar(pedido,recurso);if(previous!=null) { return previous; }
        int changed=jdbc.update("UPDATE particoes_suspensas SET estado='LIBERADA',liberada_em=statement_timestamp() WHERE topico=? AND particao=? AND offset_bloqueado=? AND estado='SUSPENSA'",
            QuarentenaStore.TOPIC,partition,offset);
        if(changed!=1) { throw new RecuperacaoRejeitadaException(RecuperacaoRejeitadaException.Codigo.SUSPENSAO_DIVERGENTE); }
        jdbc.update("UPDATE incidentes_particao SET resolvida_em=statement_timestamp() WHERE topico=? AND particao=? AND offset_origem=?",QuarentenaStore.TOPIC,partition,offset);
        return auditoria.finalizar(pedido,recurso,"CONCLUIDA");
    }
}
