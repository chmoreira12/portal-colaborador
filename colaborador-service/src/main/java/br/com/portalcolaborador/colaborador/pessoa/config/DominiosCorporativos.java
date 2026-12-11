package br.com.portalcolaborador.colaborador.pessoa.config;

import java.util.List;
import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "portal.pessoas")
public class DominiosCorporativos {
    private List<String> dominiosPermitidos = List.of();
    public List<String> getDominiosPermitidos() { return dominiosPermitidos; }
    public void setDominiosPermitidos(List<String> dominios) {
        dominiosPermitidos = dominios == null ? List.of() : dominios.stream()
                .map(dominio -> dominio.trim().toLowerCase(Locale.ROOT)).toList();
    }
    public boolean permite(String email) {
        if (email == null || email.indexOf('@') < 1) { return false; }
        return dominiosPermitidos.contains(email.substring(email.lastIndexOf('@') + 1).toLowerCase(Locale.ROOT));
    }
}
