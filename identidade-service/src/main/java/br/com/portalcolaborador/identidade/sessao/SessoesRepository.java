package br.com.portalcolaborador.identidade.sessao;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class SessoesRepository {
    private final JdbcTemplate jdbc;
    public SessoesRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional(propagation = Propagation.MANDATORY)
    public void inserir(SessaoPersistida sessao) {
        jdbc.update("""
            INSERT INTO sessoes(id,conta_id,criado_em,renovado_em,expira_inatividade_em,expira_absoluta_em,revogado_em,motivo_revogacao)
            VALUES (?,?,?,?,?,?,?,?)
            """, sessao.id(), sessao.contaId(), timestamp(sessao.criadoEm()), timestamp(sessao.renovadoEm()),
                timestamp(sessao.expiraInatividadeEm()), timestamp(sessao.expiraAbsolutaEm()), timestamp(sessao.revogadoEm()), sessao.motivoRevogacao());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void inserir(RefreshTokenPersistido token) {
        jdbc.update("""
            INSERT INTO refresh_tokens(id,sessao_id,token_hash,emitido_em,expira_em,consumido_em,revogado_em)
            VALUES (?,?,?,?,?,?,?)
            """, token.id(), token.sessaoId(), token.hash(), timestamp(token.emitidoEm()),
                timestamp(token.expiraEm()), timestamp(token.consumidoEm()), timestamp(token.revogadoEm()));
    }

    @Transactional(readOnly = true)
    public Optional<SessaoPersistida> buscar(UUID id) {
        return jdbc.query("SELECT * FROM sessoes WHERE id=?", (rs, row) -> new SessaoPersistida(
            rs.getObject("id", UUID.class), rs.getObject("conta_id", UUID.class), instante(rs.getTimestamp("criado_em")),
            instante(rs.getTimestamp("renovado_em")), instante(rs.getTimestamp("expira_inatividade_em")),
            instante(rs.getTimestamp("expira_absoluta_em")), instante(rs.getTimestamp("revogado_em")), rs.getString("motivo_revogacao")), id).stream().findFirst();
    }

    @Transactional(readOnly = true)
    public List<RefreshTokenPersistido> historico(UUID sessao) {
        return jdbc.query("SELECT * FROM refresh_tokens WHERE sessao_id=? ORDER BY emitido_em,id", (rs, row) ->
            new RefreshTokenPersistido(rs.getObject("id", UUID.class), rs.getObject("sessao_id", UUID.class), rs.getString("token_hash"),
                instante(rs.getTimestamp("emitido_em")), instante(rs.getTimestamp("expira_em")),
                instante(rs.getTimestamp("consumido_em")), instante(rs.getTimestamp("revogado_em"))), sessao);
    }

    private static Timestamp timestamp(Instant valor) { return valor == null ? null : Timestamp.from(valor); }
    private static Instant instante(Timestamp valor) { return valor == null ? null : valor.toInstant(); }
}
