package br.com.portalcolaborador.identidade.continuidade;

import java.util.UUID;
import br.com.portalcolaborador.identidade.conta.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class ContinuidadeAdministrativa {
    private final ControleAdministrativo controle;
    private final ProtecaoPessoa protecao;
    private final GerentesAptos aptos;
    private final JdbcTemplate jdbc;
    public ContinuidadeAdministrativa(ControleAdministrativo controle,ProtecaoPessoa protecao,GerentesAptos aptos,JdbcTemplate jdbc) {
        this.controle=controle;this.protecao=protecao;this.aptos=aptos;this.jdbc=jdbc;
    }
    /** Entrada interna controlada; autenticação/autorização da futura API permanecem obrigatórias. */
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=15)
    public void restringirAdministrativamente(UUID pessoa,UUID restricao,TipoRestricao tipo,long fence) {
        if(pessoa==null || restricao==null || tipo==null || fence<0) { throw new IllegalArgumentException("RESTRICAO_INVALIDA"); }
        controle.bloquear();protecao.bloquear(pessoa);
        if(aptos.pessoa(pessoa) && aptos.quantidade()<=1) { throw new UltimoGerenteAptoException(); }
        protecao.restringir(pessoa,restricao,tipo,fence);
        jdbc.update("INSERT INTO auditoria_continuidade(id,pessoa_id,restricao_id,resultado) VALUES (?,?,?,'RESTRICAO_APLICADA') ON CONFLICT(restricao_id) DO NOTHING",UUID.randomUUID(),pessoa,restricao);
    }
}
