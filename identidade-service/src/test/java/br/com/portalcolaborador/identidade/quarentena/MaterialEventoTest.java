package br.com.portalcolaborador.identidade.quarentena;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class MaterialEventoTest {
    @Test void shouldIdentifyByCanonicalKeyAndRejectUnsafeRecoveryMaterial() {
        var id=UUID.randomUUID();
        assertThat(MaterialEvento.pessoa(id.toString(),"{invalid")).isEqualTo(id);
        assertThatThrownBy(()->MaterialEvento.pessoa(null,"{}")).hasNoCause();
        assertThatThrownBy(()->MaterialEvento.pessoa("invalid-key","{}")).hasNoCause();
        assertThatThrownBy(()->MaterialEvento.pessoa(id.toString(),"{\"pessoaId\":\""+UUID.randomUUID()+"\"}")).hasNoCause();
        for(var raw:java.util.List.of("{invalid","{}","{\"token\":\"private\"}","{\"data\":{\"token\":\"private\"},\"data\":{}}","x".repeat(65537))) {
            assertThat(MaterialEvento.preservar(raw)).isNull();
        }
        var valid=br.com.portalcolaborador.identidade.EventosTeste.evento(UUID.randomUUID(),id,"GERENTE","safe@empresa.example.com","ATIVO");
        assertThat(MaterialEvento.preservar(valid)).isEqualTo(valid);
        assertThat(MaterialEvento.preservar(valid+"{\"token\":\"private\"}")).isNull();
        assertThat(MaterialEvento.uuid(id.toString().toUpperCase(java.util.Locale.ROOT))).isEqualTo(id);
        assertThat(MaterialEvento.versao("{\"aggregateVersion\":-1}")).isNull();
    }
}
