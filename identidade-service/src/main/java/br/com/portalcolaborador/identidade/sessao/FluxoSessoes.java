package br.com.portalcolaborador.identidade.sessao;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import br.com.portalcolaborador.identidade.autenticacao.*;

/** Fachada interna: resultados só atravessam esta fronteira depois do commit dos colaboradores transacionais. */
@Service
@Transactional(propagation=Propagation.NEVER)
public class FluxoSessoes {
    private final AutenticacaoCredenciais autenticacao;private final TokensRefresh refresh;
    private final TransacaoSessoes transacao;private final AuditoriaSessoes auditoria;
    public FluxoSessoes(AutenticacaoCredenciais autenticacao,TokensRefresh refresh,TransacaoSessoes transacao,AuditoriaSessoes auditoria) {this.autenticacao=autenticacao;this.refresh=refresh;this.transacao=transacao;this.auditoria=auditoria;}
    public EmissaoSessao autenticar(String email,char[] senha) {
        try {return transacao.criar(autenticacao.autenticar(email,senha));}
        catch(CredenciaisInvalidasException invalid) {auditarFalha(EventoSessao.AUTENTICACAO,"AUTENTICACAO_INVALIDA");throw new CredenciaisInvalidasException();}
        catch(RuntimeException unavailable) {throw falha(unavailable,EventoSessao.AUTENTICACAO);}
    }
    public EmissaoSessao renovar(String token) {
        ResultadoRenovacao result;
        try {result=transacao.renovar(refresh.hash(token));}
        catch(CredenciaisInvalidasException invalid) {auditarFalha(EventoSessao.RENOVACAO,"AUTENTICACAO_INVALIDA");throw new CredenciaisInvalidasException();}
        catch(RuntimeException unavailable) {throw falha(unavailable,EventoSessao.RENOVACAO);}
        if(!result.aprovado()) {throw new CredenciaisInvalidasException();}return result.emissao();
    }
    public void revogar(UUID conta,UUID sessao,MotivoRevogacao motivo) {
        try {transacao.revogar(conta,sessao,motivo);}
        catch(CredenciaisInvalidasException invalid) {auditarFalha(EventoSessao.REVOGACAO,"AUTENTICACAO_INVALIDA");throw new CredenciaisInvalidasException();}
        catch(RuntimeException unavailable) {throw falha(unavailable,EventoSessao.REVOGACAO);}
    }
    public void revogarTodas(UUID conta,MotivoRevogacao motivo) {
        try {transacao.revogarTodas(conta,motivo);}
        catch(CredenciaisInvalidasException invalid) {auditarFalha(EventoSessao.REVOGACAO_GLOBAL,"AUTENTICACAO_INVALIDA");throw new CredenciaisInvalidasException();}
        catch(RuntimeException unavailable) {throw falha(unavailable,EventoSessao.REVOGACAO_GLOBAL);}
    }
    public SessaoAutorizada validar(UUID pessoa,UUID sessao) {
        try {return transacao.validar(pessoa,sessao);}
        catch(CredenciaisInvalidasException invalid) {throw new CredenciaisInvalidasException();}
        catch(RuntimeException unavailable) {throw new AutenticacaoIndisponivelException();}
    }
    private AutenticacaoIndisponivelException falha(RuntimeException failure,EventoSessao operacao) {
        auditarFalha(failure instanceof JwtException?EventoSessao.CRIPTOGRAFIA:operacao,
            failure instanceof JwtException?"FALHA_CRIPTOGRAFICA":"FALHA_INFRAESTRUTURA");return new AutenticacaoIndisponivelException();
    }
    private void auditarFalha(EventoSessao evento,String codigo) {
        try {auditoria.rejeitada(evento,codigo);}
        catch(RuntimeException unavailable) {org.slf4j.LoggerFactory.getLogger(FluxoSessoes.class).warn("AUDITORIA_SESSAO_INDISPONIVEL");}
    }
}
