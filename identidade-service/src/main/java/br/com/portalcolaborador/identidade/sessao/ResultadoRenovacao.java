package br.com.portalcolaborador.identidade.sessao;
/** Rejeição é resultado de transação para preservar commit da revogação por reuse. */
public final class ResultadoRenovacao {
    private final EmissaoSessao emissao;
    private ResultadoRenovacao(EmissaoSessao emissao) {this.emissao=emissao;}
    static ResultadoRenovacao sucesso(EmissaoSessao emissao) {return new ResultadoRenovacao(emissao);}
    static ResultadoRenovacao rejeitado() {return new ResultadoRenovacao(null);}
    public boolean aprovado() {return emissao!=null;}
    EmissaoSessao emissao() {return emissao;}
    @Override public String toString() {return "RESULTADO_RENOVACAO_PROTEGIDO";}
}
