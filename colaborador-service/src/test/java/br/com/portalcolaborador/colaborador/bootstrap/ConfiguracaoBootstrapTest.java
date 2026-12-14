package br.com.portalcolaborador.colaborador.bootstrap;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.*;
import org.springframework.mock.env.MockEnvironment;
import static org.assertj.core.api.Assertions.*;
class ConfiguracaoBootstrapTest {
    @TempDir Path temp;
    private Path protegido(String nome,String valor)throws Exception{var p=temp.resolve(nome);Files.writeString(p,valor);Files.setPosixFilePermissions(p,PosixFilePermissions.fromString("r--------"));return p;}
    String exemplo(){return "{\"operacaoId\":\""+UUID.randomUUID()+"\",\"responsavel\":\"iam:operador\",\"nome\":\" Nome Sintético \",\"cpf\":\"529.982.247-25\",\"emailCorporativo\":\" BOOT@empresa.example.com \",\"matricula\":\" boot_001 \",\"cargo\":\" Cargo \",\"dataAdmissao\":\"2026-01-15\"}";}
    @Test void shouldReadProtectedNormalizedConfigurationWithoutPasswordOrRole()throws Exception{
        try(var factory=jakarta.validation.Validation.buildDefaultValidatorFactory()){
            var key=protegido("key",Base64.getEncoder().encodeToString(java.security.SecureRandom.getSeed(32)));
            var reader=new LeitorBootstrap(factory.getValidator());var request=reader.ler(protegido("data",exemplo()),key,"v1");
            assertThat(request.dados().cpf().equals("52998224725")).isTrue();assertThat(request.dados().emailCorporativo().equals("boot@empresa.example.com")).isTrue();
            assertThat(request.dados().matricula()).isEqualTo("BOOT_001");assertThat(request.dados().situacao()).isEqualTo(br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa.ATIVO);
            assertThat(request.toString()).isEqualTo("PEDIDO_BOOTSTRAP_PROTEGIDO");
        }
    }
    @Test void shouldRejectUnknownSensitiveFieldsAndMalformedInputSafely()throws Exception{
        try(var factory=jakarta.validation.Validation.buildDefaultValidatorFactory()){
            var reader=new LeitorBootstrap(factory.getValidator());var key=protegido("key",Base64.getEncoder().encodeToString(java.security.SecureRandom.getSeed(32)));
            int count=0;for(var data:List.of("invalid-private-input",exemplo()+" {}",exemplo().replace("{","{\"senha\":\"private-data\","),exemplo().replace("{","{\"papel\":\"GERENTE\","),exemplo().replace("{","{\"situacao\":\"ATIVO\","),exemplo().replace("2026-01-15","invalid-date"))){var file=protegido("bad"+(count++),data);assertThatThrownBy(()->reader.ler(file,key,"v1")).hasMessage("CONFIGURACAO_INVALIDA").hasNoCause();}
        }
    }
    @Test void shouldRejectWritableOrMissingConfiguration()throws Exception{
        try(var factory=jakarta.validation.Validation.buildDefaultValidatorFactory()){
            var reader=new LeitorBootstrap(factory.getValidator());var file=temp.resolve("writable");Files.writeString(file,exemplo());
            assertThatThrownBy(()->reader.ler(file,file,"v1")).hasMessage("CONFIGURACAO_INVALIDA");
            assertThatThrownBy(()->reader.ler(temp.resolve("missing"),file,"v1")).hasMessage("CONFIGURACAO_INVALIDA");
        }
    }
    @Test void shouldRejectCombinedProfilesAndWebOverrideBeforeContextCreation(){
        var guard=new ProtecaoProfileBootstrap();var env=new MockEnvironment().withProperty("spring.main.web-application-type","none").withProperty("portal.outbox.scheduling-enabled","false");env.setActiveProfiles("bootstrap","dev");
        assertThatThrownBy(()->guard.postProcessEnvironment(env,new SpringApplication(Object.class))).hasMessage("BOOTSTRAP_PROFILE_INVALIDO");env.setActiveProfiles("bootstrap");env.setProperty("spring.main.web-application-type","servlet");
        assertThatThrownBy(()->guard.postProcessEnvironment(env,new SpringApplication(Object.class))).hasMessage("BOOTSTRAP_PROFILE_INVALIDO");
        env.setProperty("spring.main.web-application-type","none");var app=new SpringApplication(Object.class);guard.postProcessEnvironment(env,app);assertThat(app.getWebApplicationType()).isEqualTo(WebApplicationType.NONE);
    }
}
