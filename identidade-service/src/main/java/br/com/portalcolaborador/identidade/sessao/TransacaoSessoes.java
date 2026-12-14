package br.com.portalcolaborador.identidade.sessao;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import br.com.portalcolaborador.identidade.autenticacao.*;
import br.com.portalcolaborador.identidade.conta.ProtecaoPessoa;
import br.com.portalcolaborador.identidade.jwt.*;

@Service
public class TransacaoSessoes {
    private final EstadoSessoes estado;private final ProtecaoPessoa protecao;private final SessoesRepository repository;
    private final TokensRefresh tokens;private final EmissorAccessToken emissor;private final PoliticaTokens politica;
    private final AuditoriaSessoes auditoria;private final RevogacaoPersistente revogacao;private final Clock clock;
    public TransacaoSessoes(EstadoSessoes estado,ProtecaoPessoa protecao,SessoesRepository repository,TokensRefresh tokens,EmissorAccessToken emissor,
            PoliticaTokens politica,AuditoriaSessoes auditoria,RevogacaoPersistente revogacao,Clock clock) {
        this.estado=estado;this.protecao=protecao;this.repository=repository;this.tokens=tokens;this.emissor=emissor;this.politica=politica;this.auditoria=auditoria;this.revogacao=revogacao;this.clock=clock;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=10)
    public EmissaoSessao criar(IdentidadeAutenticada snapshot) {
        var conta=bloquear(snapshot.contaId());
        if(!conta.elegivel() || !conta.pessoaId().equals(snapshot.pessoaId()) || conta.papel()!=snapshot.papel()
            || conta.versao()!=snapshot.versaoConta() || conta.versaoCredencial()!=snapshot.versaoCredencial()) {throw new CredenciaisInvalidasException();}
        var now=agora();var absoluta=now.plus(politica.absoluta());var inatividade=menor(now.plus(politica.refresh()),absoluta);
        var sessao=new SessaoPersistida(UUID.randomUUID(),conta.contaId(),now,now,inatividade,absoluta,null,null);
        repository.inserir(sessao);estado.vincularCredencial(sessao.id(),conta.versaoCredencial());
        var emissao=emitir(conta,sessao,now);
        auditoria.registrar(conta.contaId(),conta.pessoaId(),sessao.id(),EventoSessao.AUTENTICACAO,"CONCLUIDA","OPERACAO_CONCLUIDA");
        auditoria.registrar(conta.contaId(),conta.pessoaId(),sessao.id(),EventoSessao.CRIACAO,"CONCLUIDA","OPERACAO_CONCLUIDA");
        return emissao;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=10)
    public ResultadoRenovacao renovar(String hash) {
        var hint=estado.pista(hash);
        if(hint.isEmpty()) {return rejeitar(null,null,null);}
        var pista=hint.get();var conta=bloquear(pista.conta());
        if(!conta.pessoaId().equals(pista.pessoa())) {throw new CredenciaisInvalidasException();}
        var atual=estado.bloquearSessao(conta.contaId(),pista.sessao());var sessao=atual.dados();
        var token=estado.bloquearRefresh(hash,sessao.id());var now=agora();
        if(!atual.valida(now)) {return rejeitar(conta.contaId(),conta.pessoaId(),sessao.id());}
        if(!conta.elegivel() || !Objects.equals(atual.versaoCredencial(),conta.versaoCredencial())) {
            revogacao.revogar(conta.contaId(),conta.pessoaId(),sessao.id(),conta.elegivel()?MotivoRevogacao.CREDENCIAL_ALTERADA:MotivoRevogacao.CONTA_INELEGIVEL);
            return rejeitar(conta.contaId(),conta.pessoaId(),sessao.id());
        }
        if(token.revogadoEm()!=null) {return rejeitar(conta.contaId(),conta.pessoaId(),sessao.id());}
        if(token.consumidoEm()!=null) {
            revogacao.revogar(conta.contaId(),conta.pessoaId(),sessao.id(),MotivoRevogacao.REFRESH_REUTILIZADO);
            auditoria.registrar(conta.contaId(),conta.pessoaId(),sessao.id(),EventoSessao.REUTILIZACAO,"REJEITADA","REFRESH_REUTILIZADO");
            return ResultadoRenovacao.rejeitado();
        }
        if(!now.isBefore(token.expiraEm())) {return rejeitar(conta.contaId(),conta.pessoaId(),sessao.id());}
        estado.consumir(token.id(),now);
        var inatividade=menor(now.plus(politica.refresh()),sessao.expiraAbsolutaEm());
        if(inatividade.isBefore(sessao.expiraInatividadeEm())) {inatividade=sessao.expiraInatividadeEm();}
        estado.renovar(sessao.id(),now,inatividade);
        var nova=new SessaoPersistida(sessao.id(),sessao.contaId(),sessao.criadoEm(),now,inatividade,sessao.expiraAbsolutaEm(),null,null);
        var emissao=emitir(conta,nova,now);
        auditoria.registrar(conta.contaId(),conta.pessoaId(),sessao.id(),EventoSessao.RENOVACAO,"CONCLUIDA","OPERACAO_CONCLUIDA");
        return ResultadoRenovacao.sucesso(emissao);
    }
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=10)
    public void revogar(UUID contaId,UUID sessaoId,MotivoRevogacao motivo) {
        var conta=bloquear(contaId);estado.bloquearSessao(contaId,sessaoId);
        revogacao.revogar(contaId,conta.pessoaId(),sessaoId,Objects.requireNonNull(motivo));
    }
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=10)
    public void revogarTodas(UUID contaId,MotivoRevogacao motivo) {
        var conta=bloquear(contaId);revogacao.revogarTodas(contaId,conta.pessoaId(),Objects.requireNonNull(motivo),true);
    }
    @Transactional(readOnly=true,timeout=5)
    public SessaoAutorizada validar(UUID pessoa,UUID sessao) {return estado.consultar(pessoa,sessao,agora()).orElseThrow(CredenciaisInvalidasException::new);}
    private EstadoSessoes.ContaAtual bloquear(UUID conta) {
        var pessoa=estado.pessoa(conta).orElseThrow(CredenciaisInvalidasException::new);protecao.bloquear(pessoa);return estado.bloquearConta(conta);
    }
    private EmissaoSessao emitir(EstadoSessoes.ContaAtual conta,SessaoPersistida sessao,Instant now) {
        var refresh=tokens.gerar();repository.inserir(new RefreshTokenPersistido(UUID.randomUUID(),sessao.id(),refresh.hash(),now,sessao.expiraInatividadeEm(),null,null));
        var access=emissor.emitir(conta.pessoaId(),sessao.id(),conta.papel(),sessao.expiraInatividadeEm(),sessao.expiraAbsolutaEm());
        return new EmissaoSessao(sessao.id(),access.valor(),refresh.valor(),access.expiraEm(),sessao.expiraInatividadeEm());
    }
    private ResultadoRenovacao rejeitar(UUID conta,UUID pessoa,UUID sessao) {
        auditoria.registrar(conta,pessoa,sessao,EventoSessao.RENOVACAO,"REJEITADA","AUTENTICACAO_INVALIDA");return ResultadoRenovacao.rejeitado();
    }
    private Instant agora() {return clock.instant().truncatedTo(ChronoUnit.MICROS);}
    private static Instant menor(Instant a,Instant b) {return a.isBefore(b)?a:b;}
}
