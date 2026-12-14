package br.com.portalcolaborador.identidade.autenticacao;

import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import org.springframework.security.authentication.*;
import org.springframework.security.core.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class AutenticacaoCredenciais {
    private final AuthenticationManager manager;
    public AutenticacaoCredenciais(AuthenticationManager manager) { this.manager=manager; }
    @Transactional(propagation=Propagation.NEVER)
    public IdentidadeAutenticada autenticar(String email,char[] senha) {
        String normalizado=validar(email,senha);
        char[] copia=senha.clone();var request=new SolicitacaoCredenciais(normalizado,copia);
        Authentication result=null;
        try {
            result=manager.authenticate(request);
            if(result==null || !result.isAuthenticated() || !(result.getPrincipal() instanceof IdentidadeUserDetails user)) {
                throw new InternalAuthenticationServiceException("RESULTADO_AUTENTICACAO_INVALIDO");
            }
            return new IdentidadeAutenticada(user.contaId(),user.pessoaId(),user.papel(),user.versaoConta(),user.versaoCredencial());
        } catch(AuthenticationServiceException | ProviderNotFoundException unavailable) { throw new AutenticacaoIndisponivelException(); }
        catch(AuthenticationException invalid) { throw new CredenciaisInvalidasException(); }
        catch(RuntimeException unexpected) { throw new AutenticacaoIndisponivelException(); }
        finally {
            request.eraseCredentials();Arrays.fill(copia,'\0');
            if(result instanceof CredentialsContainer container) { container.eraseCredentials(); }
        }
    }
    private String validar(String email,char[] senha) {
        if(email==null || email.length()>1024 || senha==null || senha.length>72 || Character.codePointCount(senha,0,senha.length)<15) { throw new CredenciaisInvalidasException(); }
        String normalizado=email.trim().toLowerCase(Locale.ROOT);
        if(normalizado.isEmpty() || normalizado.length()>254) { throw new CredenciaisInvalidasException(); }
        java.nio.ByteBuffer bytes=null;
        try {
            bytes=StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap(senha));
            if(bytes.remaining()>72) { throw new CredenciaisInvalidasException(); }
        } catch(java.nio.charset.CharacterCodingException invalid) { throw new CredenciaisInvalidasException(); }
        finally { if(bytes!=null && bytes.hasArray()) { Arrays.fill(bytes.array(),(byte)0); } }
        return normalizado;
    }
}
