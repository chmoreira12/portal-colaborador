package br.com.portalcolaborador.identidade.inbox;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
@Service
public class Inbox {
    private final InboxRepository repository;private final ConteudoCanonico canonical;
    public Inbox(InboxRepository repository,ConteudoCanonico canonical) { this.repository=repository;this.canonical=canonical; }
    /** Deve ser chamada depois da âncora pessoa. A reserva só é durável junto do efeito de negócio. */
    @Transactional(propagation=Propagation.MANDATORY)
    public boolean reservar(EventoCadastro e) {
        var hash=canonical.hash(e);
        if(repository.reservar(e,hash)) { return true; }
        var existing=repository.existentes(e);
        if(existing.size()!=1) { throw new IntegridadeEventoException(IntegridadeEventoException.Motivo.INBOX_DIVERGENTE); }
        var stored=existing.getFirst();
        if(!stored.eventId().equals(e.eventId()) || !stored.pessoaId().equals(e.pessoaId()) || stored.versao()!=e.aggregateVersion()
                || !stored.tipo().equals(e.eventType()) || !stored.hash().equals(hash)) {
            throw new IntegridadeEventoException(IntegridadeEventoException.Motivo.INBOX_DIVERGENTE);
        }
        return false;
    }
}
