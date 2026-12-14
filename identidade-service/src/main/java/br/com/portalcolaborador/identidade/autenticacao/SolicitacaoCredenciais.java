package br.com.portalcolaborador.identidade.autenticacao;

import java.io.NotSerializableException;
import java.io.ObjectStreamException;
import java.nio.CharBuffer;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

@JsonIgnoreProperties({"credentials","principal","name","details"})
final class SolicitacaoCredenciais extends UsernamePasswordAuthenticationToken {
    private static final long serialVersionUID=1L;
    SolicitacaoCredenciais(String email,char[] senha) { super(email,CharBuffer.wrap(senha)); }
    @Override public String toString() { return "CREDENCIAIS_PROTEGIDAS"; }
    @java.io.Serial private Object writeReplace() throws ObjectStreamException { throw new NotSerializableException("CREDENCIAIS_NAO_SERIALIZAVEIS"); }
}
