package br.com.portalcolaborador.colaborador.bootstrap;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import br.com.portalcolaborador.colaborador.pessoa.dto.GerenteCreateRequest;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;
public final class PedidoBootstrap {
    private final UUID operacao;private final String responsavel,versao;
    private final GerenteCreateRequest dados;private final SecretKeySpec chave;
    public PedidoBootstrap(UUID operacao,String responsavel,GerenteCreateRequest dados,byte[] chave,String versao) {
        if(operacao==null || responsavel==null || !responsavel.trim().matches("[A-Za-z0-9][A-Za-z0-9._:/-]{0,119}")
            || dados==null || dados.situacao()!=SituacaoPessoa.ATIVO || chave==null || chave.length!=32 || versao==null || !versao.matches("[A-Za-z0-9_-]{1,40}")) { throw new BootstrapRejeitadoException(BootstrapRejeitadoException.Codigo.CONFIGURACAO_INVALIDA); }
        this.operacao=operacao;this.responsavel=responsavel.trim();this.dados=dados;this.chave=new SecretKeySpec(chave,"HmacSHA256");this.versao=versao;
    }
    public UUID operacao(){return operacao;} public String responsavel(){return responsavel;} public String versao(){return versao;} public GerenteCreateRequest dados(){return dados;}
    public byte[] assinatura(byte[] canonico) {
        try {var mac=Mac.getInstance("HmacSHA256");mac.init(chave);mac.update(("bootstrap:v1:"+responsavel+"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));return mac.doFinal(canonico);}
        catch(java.security.GeneralSecurityException ex){throw new IllegalStateException("HMAC_BOOTSTRAP_INDISPONIVEL");}
    }
    @Override public String toString(){return "PEDIDO_BOOTSTRAP_PROTEGIDO";}
}
