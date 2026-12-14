package br.com.portalcolaborador.colaborador;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ColaboradorServiceApplication {

    public static void main(String[] args) {
        var context = SpringApplication.run(ColaboradorServiceApplication.class, args);
        if (java.util.Arrays.asList(context.getEnvironment().getActiveProfiles()).contains("bootstrap")) {
            System.exit(SpringApplication.exit(context));
        }
    }

}
