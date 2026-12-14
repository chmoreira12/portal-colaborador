package br.com.portalcolaborador.identidade.convite;
import java.time.*;
import org.springframework.stereotype.Service;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
@Service
public class EnvioConvites {
    private final java.util.concurrent.atomic.AtomicLong ultimoAlerta=new java.util.concurrent.atomic.AtomicLong();
    private final io.micrometer.observation.ObservationRegistry observations;
    private final FilaConvites fila;private final CriptografiaConvites crypto;private final Tokens tokens;private final JavaMailSender sender;
    private final ConfiguracaoConvites.Parametros config;
    public EnvioConvites(FilaConvites fila,CriptografiaConvites crypto,Tokens tokens,JavaMailSender sender,ConfiguracaoConvites.ConfiguracaoValidada config,io.micrometer.observation.ObservationRegistry observations) {
        this.observations=observations;this.fila=fila;this.crypto=crypto;this.tokens=tokens;this.sender=sender;this.config=config.parametros();
    }
    private void foraDeTransacao() {
        if(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()) { throw new IllegalStateException("SMTP_FORA_DA_TRANSACAO"); }
    }
    public void executar() {
        foraDeTransacao();
        for(int n=0;n<config.getLote();n++) { if(!fila.expirarUma()) { break; } }
        long limite=System.nanoTime()+Duration.ofSeconds(30).toNanos();
        for(int n=0;n<config.getLote() && !Thread.currentThread().isInterrupted() && System.nanoTime()<limite;n++) {
            var next=fila.adquirir();if(next.isEmpty()) { return; }enviar(next.orElseThrow());
        }
    }
    private boolean transitoria(Throwable exception) {
        var seen=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Throwable,Boolean>());
        var pending=new java.util.ArrayDeque<Throwable>();pending.add(exception);
        while(!pending.isEmpty() && seen.size()<32) {
            var cause=pending.removeFirst();if(!seen.add(cause)) { continue; }
            if(cause instanceof java.io.IOException || cause instanceof org.springframework.dao.TransientDataAccessException) { return true; }
            if(cause.getCause()!=null) { pending.add(cause.getCause()); }
            if(cause instanceof jakarta.mail.MessagingException message && message.getNextException()!=null) { pending.add(message.getNextException()); }
            if(cause instanceof MailSendException mail) { java.util.Collections.addAll(pending,mail.getMessageExceptions()); }
        }
        return false;
    }
    public void enviar(FilaConvites.Lease lease) {
        foraDeTransacao();
        io.micrometer.observation.Observation.createNotStarted("portal.convites.envio",observations).observe(()->processar(lease));
    }
    private void processar(FilaConvites.Lease lease) {
        var optional=fila.preparar(lease);if(optional.isEmpty()) { return; }var envio=optional.orElseThrow();
        try {
            String token=crypto.decifrar(envio.material,envio.id,envio.conta,envio.convite);
            if(!tokens.hash(token).equals(envio.hash)) { throw new MaterialConviteInvalidoException(); }
            if(!fila.leaseValido(lease)) { return; }
            var message=new SimpleMailMessage();message.setFrom(config.getRemetente());message.setTo(envio.email);
            message.setSubject("Ative sua conta no Portal do Colaborador");
            message.setText("Olá!\n\nVocê recebeu um convite para ativar sua conta no Portal do Colaborador.\n"+
                "Defina sua senha pelo link abaixo. O convite é válido por 24 horas a partir da emissão.\n\n"+
                config.getOrigem()+"/ativacao#token="+token+"\n\nSe não reconhece esta solicitação, ignore esta mensagem. Nenhuma senha inicial foi enviada.\n\nPortal do Colaborador");
            sender.send(message);fila.confirmar(lease);
        } catch(RuntimeException ex) {
            boolean permanente=ex instanceof MailAuthenticationException || ex instanceof MailParseException
                || ex instanceof ConviteInvalidoException || ex instanceof MaterialConviteInvalidoException;
            String code=permanente?"ENVIO_PERMANENTE":transitoria(ex)?"ENVIO_TRANSITORIO":"ENVIO_DESCONHECIDO";
            try { fila.falhar(lease,permanente,code); }
            catch(RuntimeException unavailable) { code="CONFIRMACAO_ENVIO_INDISPONIVEL"; }
            long now=System.currentTimeMillis(),previous=ultimoAlerta.get();
            if(now-previous>=30000 && ultimoAlerta.compareAndSet(previous,now)) { org.slf4j.LoggerFactory.getLogger(EnvioConvites.class).warn("NOTIFICACAO_FALHOU codigo={}",code); }
        }
    }
}
