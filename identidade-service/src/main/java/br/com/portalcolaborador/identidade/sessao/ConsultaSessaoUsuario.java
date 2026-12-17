package br.com.portalcolaborador.identidade.sessao;
import java.util.UUID;
import org.springframework.stereotype.Service;
import br.com.portalcolaborador.identidade.conta.Papel;
import br.com.portalcolaborador.identidade.autenticacao.CredenciaisInvalidasException;
/** Comparação compartilhada por autenticação local e contrato interno de sessão. */
@Service
public class ConsultaSessaoUsuario {
    private final FluxoSessoes sessoes;
    public ConsultaSessaoUsuario(FluxoSessoes sessoes){this.sessoes=sessoes;}
    public boolean validar(UUID pessoa,UUID sid,Papel papel){
        try{return sessoes.validar(pessoa,sid).papel()==papel;}
        catch(CredenciaisInvalidasException invalid){return false;}
    }
}
