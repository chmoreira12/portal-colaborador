package br.com.portalcolaborador.colaborador.integration;
import java.time.LocalDate;
import java.util.UUID;
import br.com.portalcolaborador.colaborador.ColaboradorServiceApplication;
import br.com.portalcolaborador.colaborador.application.ComandosCadastrais;
import br.com.portalcolaborador.colaborador.idempotencia.ContextoComando;
import br.com.portalcolaborador.colaborador.outbox.PollingOutbox;
import br.com.portalcolaborador.colaborador.pessoa.dto.GerenteCreateRequest;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
/** Launcher exclusivamente de teste, ausente do JAR/imagem produtiva e sem HTTP. */
public final class CadastroPublicacaoFixture {
    private CadastroPublicacaoFixture() { }
    public static void main(String[] args) {
        try(var context=new SpringApplicationBuilder(ColaboradorServiceApplication.class).web(WebApplicationType.NONE)
                .properties("portal.pessoas.dominios-permitidos[0]=empresa.example.com","portal.outbox.scheduling-enabled=false").run()) {
            var response=context.getBean(ComandosCadastrais.class).cadastrarGerente(new ContextoComando(UUID.randomUUID(),UUID.randomUUID()),
                    new GerenteCreateRequest("Pessoa sintética","52998224725","cross@empresa.example.com","CROSS_001","Cargo",null,
                            LocalDate.of(2026,1,15),null,SituacaoPessoa.ATIVO));
            if(context.getBean(PollingOutbox.class).processar()!=1) { throw new IllegalStateException("Publicação de teste não processada."); }
            var jdbc=context.getBean(org.springframework.jdbc.core.JdbcTemplate.class);
            if(!Long.valueOf(1).equals(jdbc.queryForObject("SELECT count(*) FROM eventos_outbox WHERE pessoa_id=? AND estado='PUBLICADO'",Long.class,response.id()))) {
                throw new IllegalStateException("Publicação de teste não confirmada.");
            }
            System.out.println("FIXTURE_PESSOA="+response.id());
        }
    }
}
