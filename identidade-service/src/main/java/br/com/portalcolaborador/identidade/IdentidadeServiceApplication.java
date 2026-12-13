package br.com.portalcolaborador.identidade;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
@SpringBootApplication
public class IdentidadeServiceApplication {
    public static void main(String[] args) {
        var context=SpringApplication.run(IdentidadeServiceApplication.class,args);
        if(java.util.Arrays.asList(context.getEnvironment().getActiveProfiles()).contains("recuperacao")) {
            System.exit(SpringApplication.exit(context));
        }
    }
}
