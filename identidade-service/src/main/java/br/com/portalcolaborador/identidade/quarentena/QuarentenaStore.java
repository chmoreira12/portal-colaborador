package br.com.portalcolaborador.identidade.quarentena;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import br.com.portalcolaborador.identidade.conta.ProtecaoPessoa;
import br.com.portalcolaborador.identidade.kafka.FalhaConsumo;

@Service
public class QuarentenaStore {
    public static final String TOPIC="portal.pessoas.cadastro.v1";
    private final br.com.portalcolaborador.identidade.sessao.RevogacaoPersistente revogacao;
    private final JdbcTemplate jdbc;private final ProtecaoPessoa protecao;
    public QuarentenaStore(JdbcTemplate jdbc,ProtecaoPessoa protecao,br.com.portalcolaborador.identidade.sessao.RevogacaoPersistente revogacao) { this.jdbc=jdbc;this.protecao=protecao;this.revogacao=revogacao; }
    private static final RowMapper<Ocorrencia> MAPPER=(rs,row)->new Ocorrencia(rs.getObject("id",UUID.class),rs.getString("topico"),rs.getInt("particao"),rs.getLong("offset_origem"),
            rs.getObject("pessoa_id",UUID.class),rs.getObject("event_id",UUID.class),rs.getObject("aggregate_version",Long.class),rs.getString("payload"),rs.getString("codigo"),
            rs.getString("origem"),rs.getString("estado_dlt"),rs.getString("estado"),rs.getTimestamp("criada_em").toInstant());
    public Optional<Ocorrencia> buscar(String topic,int partition,long offset) {
        return jdbc.query("SELECT * FROM ocorrencias_kafka WHERE topico=? AND particao=? AND offset_origem=?",MAPPER,topic,partition,offset).stream().findFirst();
    }
    public Ocorrencia buscar(UUID id) { return jdbc.queryForObject("SELECT * FROM ocorrencias_kafka WHERE id=?",MAPPER,id); }
    public boolean aberta(UUID pessoa) { return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM quarentenas_pessoa WHERE pessoa_id=? AND estado IN ('ABERTA','RECUPERANDO'))",Boolean.class,pessoa)); }
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=10)
    public Ocorrencia registrar(ConsumerRecord<String,String> record,String codigo) {
        var pessoa=MaterialEvento.pessoa(record.key(),record.value());protecao.bloquear(pessoa);
        var existing=buscar(record.topic(),record.partition(),record.offset());
        if(existing.isPresent()) { conferir(record,existing.get());return existing.get(); }
        jdbc.update("""
                INSERT INTO quarentenas_pessoa(pessoa_id,estado) VALUES (?,'ABERTA')
                ON CONFLICT(pessoa_id) DO UPDATE SET estado='ABERTA',aberta_em=statement_timestamp(),encerrada_em=NULL
                """,pessoa);
        revogacao.revogarPessoa(pessoa,br.com.portalcolaborador.identidade.sessao.MotivoRevogacao.QUARENTENA);
        return inserir(record,pessoa,codigo,"ORIGEM","PENDENTE");
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public boolean reterSeAberta(ConsumerRecord<String,String> record) {
        var pessoa=MaterialEvento.pessoa(record.key(),record.value());protecao.bloquear(pessoa);
        if(!aberta(pessoa)) { return false; }
        var existing=buscar(record.topic(),record.partition(),record.offset());
        if(existing.isPresent()) {
            var e=existing.get();conferir(record,e);
            if("ORIGEM".equals(e.origem()) && !"CONFIRMADA".equals(e.dlt())) { throw new FalhaConsumo(FalhaConsumo.Tipo.PERMANENTE,e.codigo()); }
            if(e.payload()==null) { throw new FalhaConsumo(FalhaConsumo.Tipo.SUSPENSA,"MATERIAL_INSEGURO"); }
            return true;
        }
        if(MaterialEvento.preservar(record.value())==null) { throw new FalhaConsumo(FalhaConsumo.Tipo.SUSPENSA,"MATERIAL_INSEGURO"); }
        inserir(record,pessoa,"AGREGADO_QUARENTENA","POSTERIOR","NAO_EXIGIDA");return true;
    }
    private Ocorrencia inserir(ConsumerRecord<String,String> r,UUID pessoa,String code,String origin,String dlt) {
        if(!TOPIC.equals(r.topic())) { throw new FalhaConsumo(FalhaConsumo.Tipo.SUSPENSA,"ORIGEM_INVALIDA"); }
        var id=UUID.randomUUID();
        jdbc.update("""
                INSERT INTO ocorrencias_kafka(id,topico,particao,offset_origem,pessoa_id,event_id,aggregate_version,payload,hash_original,codigo,origem,estado_dlt)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?)
                """,id,r.topic(),r.partition(),r.offset(),pessoa,MaterialEvento.eventId(r.value()),MaterialEvento.versao(r.value()),MaterialEvento.preservar(r.value()),hash(r.value()),code,origin,dlt);
        return buscar(id);
    }
    private String hash(String payload) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((payload==null?"":payload).getBytes(StandardCharsets.UTF_8))); }
        catch(NoSuchAlgorithmException ex) { throw new IllegalStateException("HASH_INDISPONIVEL"); }
    }
    /** Não liberar partição se o material necessário continuar indisponível ou divergente. */
    public void conferirRetomada(ConsumerRecord<String,String> record) {
        buscar(record.topic(),record.partition(),record.offset()).ifPresent(event->{
            conferir(record,event);
            if(event.payload()==null) { throw new FalhaConsumo(FalhaConsumo.Tipo.SUSPENSA,"MATERIAL_INSEGURO"); }
        });
    }
    private void conferir(ConsumerRecord<String,String> r,Ocorrencia e) {
        var stored=jdbc.queryForObject("SELECT hash_original FROM ocorrencias_kafka WHERE id=?",String.class,e.id());
        if(!e.pessoaId().equals(MaterialEvento.pessoa(r.key(),r.value())) || !hash(r.value()).equals(stored)) {
            throw new FalhaConsumo(FalhaConsumo.Tipo.SUSPENSA,"TRANSPORTE_DIVERGENTE");
        }
    }
    @Transactional(timeout=10)
    public void confirmarDlt(UUID id) {
        jdbc.update("UPDATE ocorrencias_kafka SET estado_dlt='CONFIRMADA',dlt_confirmada_em=statement_timestamp() WHERE id=? AND estado_dlt='PENDENTE'",id);
        if(!"CONFIRMADA".equals(buscar(id).dlt())) { throw new FalhaConsumo(FalhaConsumo.Tipo.DESCONHECIDA,"CONFIRMACAO_DLT_FALHOU"); }
    }
    @Transactional(timeout=10)
    public void suspender(String topic,int partition,long offset,String code) {
        jdbc.update("INSERT INTO incidentes_particao(topico,particao,offset_origem,codigo) VALUES (?,?,?,?) ON CONFLICT DO NOTHING",topic,partition,offset,code);
        jdbc.update("""
                INSERT INTO particoes_suspensas(topico,particao,offset_bloqueado,codigo) VALUES (?,?,?,?)
                ON CONFLICT(topico,particao) DO UPDATE SET offset_bloqueado=CASE WHEN particoes_suspensas.estado='LIBERADA' THEN excluded.offset_bloqueado ELSE LEAST(particoes_suspensas.offset_bloqueado,excluded.offset_bloqueado) END,
                estado='SUSPENSA',codigo=excluded.codigo,liberada_em=NULL
                """,topic,partition,offset,code);
    }
    public Optional<Long> suspensao(String topic,int partition) {
        return jdbc.query("SELECT offset_bloqueado FROM particoes_suspensas WHERE topico=? AND particao=? AND estado='SUSPENSA'",(rs,row)->rs.getLong(1),topic,partition).stream().findFirst();
    }
}
