package br.com.portalcolaborador.security.common;
public final class VerificacaoUsuarioIndisponivelException extends org.springframework.security.authentication.AuthenticationServiceException {
    public enum Motivo { MATERIAL_CRIPTOGRAFICO,PERSISTENCIA,COMUNICACAO,CREDENCIAL_SERVICO,CONTRATO,TIMEOUT,CIRCUITO_ABERTO,SATURACAO,TOKEN_SERVICO,INTEGRACAO,TRANSACAO_LOCAL,INTERNA }
    private final Motivo motivo;
    public VerificacaoUsuarioIndisponivelException(Motivo motivo){super("VERIFICACAO_USUARIO_INDISPONIVEL");this.motivo=motivo;}
    public Motivo motivo(){return motivo;}
}
