package br.com.portalcolaborador.identidade.sessao;
import java.time.*;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.oauth2.jwt.*;
@TestConfiguration(proxyBeanMethods=false)
public class ConfiguracaoTesteSessoes {
    @Bean @Primary public RelogioTeste relogioSessaoTeste() {return new RelogioTeste();}
    @Bean @Primary public AssinadorTeste assinadorSessaoTeste(@Qualifier("jwtEncoder") JwtEncoder delegate) {return new AssinadorTeste(delegate);}
    public static final class RelogioTeste extends Clock {
        private final AtomicReference<Instant> now=new AtomicReference<>(Instant.parse("2026-12-14T12:00:00Z"));
        public void definir(Instant value) {now.set(value);}
        public void avancar(Duration duration) {now.updateAndGet(i->i.plus(duration));}
        @Override public ZoneId getZone() {return ZoneOffset.UTC;}
        @Override public Clock withZone(ZoneId zone) {return zone.equals(ZoneOffset.UTC)?this:Clock.fixed(instant(),zone);}
        @Override public Instant instant() {return now.get();}
    }
    public static final class AssinadorTeste implements JwtEncoder {
        private final JwtEncoder delegate;public boolean falhar;public Runnable observar=()->{};
        private AssinadorTeste(JwtEncoder delegate) {this.delegate=delegate;}
        @Override public Jwt encode(JwtEncoderParameters parameters) {observar.run();if(falhar) {throw new JwtEncodingException("FALHA_ASSINATURA_TESTE");}return delegate.encode(parameters);}
    }
}
