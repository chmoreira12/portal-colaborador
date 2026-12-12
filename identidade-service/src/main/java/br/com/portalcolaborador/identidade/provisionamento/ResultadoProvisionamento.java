package br.com.portalcolaborador.identidade.provisionamento;
/** Somente pré-condição de domínio; não autoriza acesso nem envia convite. */
public record ResultadoProvisionamento(boolean duplicado,boolean elegivelParaIniciarAtivacao) { }
