package br.com.portalcolaborador.identidade.kafka;

/** Somente classificação e código allowlisted; nenhuma causa/payload atravessa o adapter Kafka. */
public class FalhaConsumo extends RuntimeException {
    public enum Tipo { TRANSITORIA, PERMANENTE, DESCONHECIDA, SUSPENSA }
    private final Tipo tipo;
    private final String codigo;
    public FalhaConsumo(Tipo tipo,String codigo) {
        super("KAFKA_CONSUMO_INTERROMPIDO");this.tipo=tipo;this.codigo=codigo;
    }
    public Tipo tipo() { return tipo; }
    public String codigo() { return codigo; }
}
