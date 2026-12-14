package br.com.portalcolaborador.identidade.provisionamento;
import br.com.portalcolaborador.identidade.conta.*;
import br.com.portalcolaborador.identidade.inbox.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
@Service
public class ProvisionamentoContas {
    private final br.com.portalcolaborador.identidade.convite.EmissorConvites convites;
    private final ContratoCadastro contrato;private final ProtecaoPessoa protecao;private final Inbox inbox;private final ContaRepository contas;
    public ProvisionamentoContas(ContratoCadastro contrato,ProtecaoPessoa protecao,Inbox inbox,ContaRepository contas,br.com.portalcolaborador.identidade.convite.EmissorConvites convites) {
        this.convites=convites;this.contrato=contrato;this.protecao=protecao;this.inbox=inbox;this.contas=contas;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=10)
    public ResultadoProvisionamento processar(String payload) {
        return aplicar(contrato.validar(payload));
    }
    @Transactional(isolation=Isolation.READ_COMMITTED,timeout=10)
    public ResultadoProvisionamento processarKafka(String key,String payload) {
        var event=contrato.validar(payload);
        if(key==null || !key.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
                || !java.util.UUID.fromString(key).equals(event.pessoaId())) {
            throw new IntegridadeEventoException(IntegridadeEventoException.Motivo.CHAVE_INVALIDA);
        }
        return aplicar(event);
    }
    private ResultadoProvisionamento aplicar(EventoCadastro event) {
        protecao.bloquear(event.pessoaId());
        if(protecao.quarentenaAberta(event.pessoaId())) { throw new IntegridadeEventoException(IntegridadeEventoException.Motivo.QUARENTENA_ATIVA); }
        boolean nova=inbox.reservar(event);
        var existing=contas.findByPessoaId(event.pessoaId());
        boolean possuiRestricoes=protecao.possuiRestricoes(event.pessoaId());
        if(!nova) {
            var account=existing.orElseThrow(()->new IntegridadeEventoException(IntegridadeEventoException.Motivo.CONTA_DIVERGENTE));
            if(account.getPapel()!=event.data().papel() || account.getVersaoObservada()<event.aggregateVersion()
                    || (account.getVersaoObservada()==event.aggregateVersion()
                        && (!account.getEmailCorporativo().equals(event.data().emailCorporativo()) || account.getSituacaoCadastral()!=event.data().situacao()))) {
                throw new IntegridadeEventoException(IntegridadeEventoException.Motivo.CONTA_DIVERGENTE);
            }
            return new ResultadoProvisionamento(true,account.elegivelParaIniciarAtivacao(possuiRestricoes));
        }
        if(existing.isPresent()) { throw new IntegridadeEventoException(IntegridadeEventoException.Motivo.VERSAO_NAO_APLICAVEL); }
        var account=contas.saveAndFlush(new Conta(event.pessoaId(),event.data().emailCorporativo(),event.data().papel(),event.data().situacao(),event.aggregateVersion()));
        convites.iniciar(event.pessoaId());
        return new ResultadoProvisionamento(false,account.elegivelParaIniciarAtivacao(possuiRestricoes));
    }
}
