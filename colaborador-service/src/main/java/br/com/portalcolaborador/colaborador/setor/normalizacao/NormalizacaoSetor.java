package br.com.portalcolaborador.colaborador.setor.normalizacao;

import java.util.Locale;

public final class NormalizacaoSetor {

    private NormalizacaoSetor() {
    }

    public static String nome(String nome) {
        return nome == null ? null : nome.trim();
    }

    public static String sigla(String sigla) {
        return sigla == null ? null : sigla.trim().toUpperCase(Locale.ROOT);
    }

    public static String descricao(String descricao) {
        return descricao == null || descricao.trim().isEmpty() ? null : descricao.trim();
    }
}
