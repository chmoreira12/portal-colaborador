package br.com.portalcolaborador.identidade.recuperacao;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
@Service
public class AuditoriaRecuperacao {
    private final JdbcTemplate jdbc;
    public AuditoriaRecuperacao(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    @Transactional(propagation=Propagation.MANDATORY)
    public String iniciar(PedidoRecuperacao p,String recurso) {
        int inserted=jdbc.update("INSERT INTO recuperacoes_kafka(operacao_id,recurso,responsavel,motivo,resultado) VALUES (?,?,?,?,'EM_ANDAMENTO') ON CONFLICT DO NOTHING",
            p.operacaoId(),recurso,p.responsavel(),p.motivo().name());
        if(inserted==1) { return null; }
        var row=jdbc.queryForMap("SELECT * FROM recuperacoes_kafka WHERE operacao_id=? FOR UPDATE",p.operacaoId());
        return conferir(p,recurso,row);
    }
    public String anterior(PedidoRecuperacao p,String recurso) {
        var rows=jdbc.queryForList("SELECT * FROM recuperacoes_kafka WHERE operacao_id=?",p.operacaoId());
        return rows.isEmpty()?null:conferir(p,recurso,rows.getFirst());
    }
    private String conferir(PedidoRecuperacao p,String recurso,Map<String,Object> row) {
        if(!recurso.equals(row.get("recurso")) || !p.responsavel().equals(row.get("responsavel")) || !p.motivo().name().equals(row.get("motivo"))) {
            throw new RecuperacaoRejeitadaException(RecuperacaoRejeitadaException.Codigo.OPERACAO_DIVERGENTE);
        }
        return (String)row.get("resultado");
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public String finalizar(PedidoRecuperacao p,String recurso,String resultado) {
        jdbc.update("UPDATE recuperacoes_kafka SET resultado=? WHERE operacao_id=?",resultado,p.operacaoId());
        tentativa(p,recurso,resultado);return resultado;
    }
    @Transactional(propagation=Propagation.REQUIRES_NEW,timeout=10)
    public String rejeitar(PedidoRecuperacao p,String recurso,String codigo) {
        String resultado="REJEITADA_"+codigo;
        if(!codigo.matches("[A-Z0-9_]{1,29}")) { throw new IllegalArgumentException("CODIGO_RECUPERACAO_INVALIDO"); }
        jdbc.update("INSERT INTO recuperacoes_kafka(operacao_id,recurso,responsavel,motivo,resultado) VALUES (?,?,?,?,?) ON CONFLICT DO NOTHING",
            p.operacaoId(),recurso,p.responsavel(),p.motivo().name(),resultado);
        tentativa(p,recurso,resultado);return "REJEITADA";
    }
    private void tentativa(PedidoRecuperacao p,String recurso,String resultado) {
        jdbc.update("INSERT INTO auditoria_recuperacao(id,operacao_id,recurso,responsavel,motivo,resultado) VALUES (?,?,?,?,?,?)",
            UUID.randomUUID(),p.operacaoId(),recurso,p.responsavel(),p.motivo().name(),resultado);
    }
}
