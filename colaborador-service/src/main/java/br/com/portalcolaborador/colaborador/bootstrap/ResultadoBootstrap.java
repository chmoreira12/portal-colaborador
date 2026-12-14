package br.com.portalcolaborador.colaborador.bootstrap;
import java.util.UUID;
public record ResultadoBootstrap(Estado estado,UUID operacao,UUID pessoa,UUID evento) {
    public enum Estado { CONCLUIDO, REPLAY }
}
