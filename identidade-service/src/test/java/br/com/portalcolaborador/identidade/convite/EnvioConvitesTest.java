package br.com.portalcolaborador.identidade.convite;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.*;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
@ExtendWith(OutputCaptureExtension.class)
class EnvioConvitesTest {
    @Test void shouldClassifyFailuresByTypeWithoutLoggingMessages(CapturedOutput logs) throws Exception {
        var invalid=new MailSendException("private-data",new jakarta.mail.SendFailedException("private-data",null,null,null,new jakarta.mail.Address[]{new jakarta.mail.internet.InternetAddress("invalid@empresa.example.com")}));
        for(var failure:List.of(invalid,new MailAuthenticationException("private-data"),new MailSendException("private-data",new java.net.ConnectException()),new IllegalStateException("private-data"))) {
            var fila=mock(FilaConvites.class);var sender=mock(JavaMailSender.class);var p=new ConfiguracaoConvites.Parametros();p.setChave(ConfiguracaoTesteConvites.CHAVE);p.setVersaoChave("teste");p.setOrigem("http://127.0.0.1:4200");p.setRemetente("portal@example.com");
            var config=new ConfiguracaoConvites.ConfiguracaoValidada(p);var crypto=new CriptografiaConvites(config);var tokens=new Tokens();var token=tokens.gerar();
            var id=UUID.randomUUID();var account=UUID.randomUUID();var convite=UUID.randomUUID();var lease=new FilaConvites.Lease(id,UUID.randomUUID(),1);
            when(fila.preparar(lease)).thenReturn(Optional.of(new FilaConvites.Envio(id,account,convite,"smtp@empresa.example.com",token.hash(),crypto.cifrar(token.valor(),id,account,convite),true)));
            when(fila.leaseValido(lease)).thenReturn(true);doThrow(failure).when(sender).send(any(SimpleMailMessage.class));
            var service=new EnvioConvites(fila,crypto,tokens,sender,config,io.micrometer.observation.ObservationRegistry.create());service.enviar(lease);
            boolean permanent=failure==invalid || failure instanceof MailAuthenticationException;
            String code=permanent?"ENVIO_PERMANENTE":failure instanceof MailSendException?"ENVIO_TRANSITORIO":"ENVIO_DESCONHECIDO";
            verify(fila).falhar(lease,permanent,code);verify(fila,never()).confirmar(any());
            assertThat(logs.getAll().contains(token.valor())).isFalse();assertThat(logs.getAll().contains("smtp@empresa.example.com")).isFalse();
        }
        assertThat(logs.getAll().contains("private-data")).isFalse();
    }
}
