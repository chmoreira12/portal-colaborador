package br.com.portalcolaborador.identidade.integration;
import br.com.portalcolaborador.identidade.IdentidadeServiceApplication;
import br.com.portalcolaborador.identidade.convite.AtivacaoContas;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
/** Exclusivamente no classpath de teste; nunca no JAR/imagem produtivos. */
public final class AtivacaoFixture {
    private AtivacaoFixture() { }
    public static void main(String[] args) {
        char[] senha=System.getenv("PORTAL_TEST_PASSWORD").toCharArray();int resultado=0;
        try(var context=new SpringApplicationBuilder(IdentidadeServiceApplication.class).web(WebApplicationType.NONE).profiles("test")
                .run("--spring.kafka.listener.auto-startup=false")) {
            context.getBean(AtivacaoContas.class).ativar(System.getenv("PORTAL_TEST_TOKEN"),senha);
            System.out.println("ATIVACAO_TESTE_CONCLUIDA");
            System.out.println("GERENTE_APTO_TESTE="+(context.getBean(br.com.portalcolaborador.identidade.continuidade.GerentesAptos.class).quantidade()>0));
        } catch(RuntimeException ex) { System.err.println("ATIVACAO_TESTE_FALHOU");resultado=2; }
        finally { java.util.Arrays.fill(senha,'\0'); }
        if(resultado!=0) {System.exit(resultado);}
    }
}
