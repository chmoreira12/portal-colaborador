package br.com.portalcolaborador.colaborador.identidade;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
@ConfigurationProperties("portal.identidade.resiliencia")
public record ResilienciaIdentidadeProperties(@DefaultValue("8") int concorrentes,@DefaultValue("50ms") Duration espera,
        @DefaultValue("10") int janela,@DefaultValue("5") int minimo,@DefaultValue("50") float percentual,
        @DefaultValue("30s") Duration aberto,@DefaultValue("2") int halfOpen,@DefaultValue("2") int tentativas,@DefaultValue("100ms") Duration atraso) {
    public ResilienciaIdentidadeProperties {
        if(concorrentes<1 || concorrentes>16 || espera==null || espera.isNegative() || espera.compareTo(Duration.ofSeconds(1))>0
                || janela<2 || janela>100 || minimo<2 || minimo>janela || !Float.isFinite(percentual) || percentual<1 || percentual>100
                || aberto==null || aberto.isNegative() || aberto.isZero() || aberto.compareTo(Duration.ofMinutes(2))>0
                || halfOpen<1 || halfOpen>10 || tentativas<1 || tentativas>2 || atraso==null || atraso.isNegative() || atraso.compareTo(Duration.ofSeconds(1))>0) {
            throw new IllegalArgumentException("CONFIGURACAO_RESILIENCIA_INVALIDA");
        }
    }
}
