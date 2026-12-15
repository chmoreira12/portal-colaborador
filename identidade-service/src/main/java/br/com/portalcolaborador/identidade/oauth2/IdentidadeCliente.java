package br.com.portalcolaborador.identidade.oauth2;
import java.util.*;
/** Snapshot preliminar: emissão futura exige nova validação autoritativa. */
public record IdentidadeCliente(UUID id,String clientId,Set<String> scopes) {
    public IdentidadeCliente {scopes=Set.copyOf(scopes);}
    @Override public String toString() {return "CLIENTE_AUTENTICADO";}
}
