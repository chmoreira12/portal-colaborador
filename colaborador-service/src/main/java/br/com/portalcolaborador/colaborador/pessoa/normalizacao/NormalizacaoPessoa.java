package br.com.portalcolaborador.colaborador.pessoa.normalizacao;

import java.util.Locale;
import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber.PhoneNumber;

public final class NormalizacaoPessoa {
    private static final PhoneNumberUtil TELEFONES = PhoneNumberUtil.getInstance();
    private NormalizacaoPessoa() { }
    public static String texto(String valor) { return valor == null ? null : valor.trim(); }
    public static String cpf(String valor) {
        var cpf = texto(valor);
        return cpf != null && cpf.matches("[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2}")
                ? cpf.replace(".", "").replace("-", "") : cpf;
    }
    public static String email(String valor) {
        return valor == null ? null : valor.trim().toLowerCase(Locale.ROOT);
    }
    public static String matricula(String valor) {
        return valor == null ? null : valor.trim().toUpperCase(Locale.ROOT);
    }
    public static String telefone(String valor) {
        var texto = texto(valor);
        if (texto == null || texto.isEmpty()) { return null; }
        var numero = numeroValido(texto);
        return numero == null ? texto : TELEFONES.format(numero, PhoneNumberUtil.PhoneNumberFormat.E164);
    }
    public static boolean telefoneValido(String valor) {
        return valor == null || numeroValido(valor) != null;
    }
    private static PhoneNumber numeroValido(String valor) {
        if (!valor.matches("(?:[0-9]{10,11}|\\+[1-9][0-9]{1,14})")) { return null; }
        try {
            var numero = TELEFONES.parse(valor, valor.startsWith("+") ? null : "BR");
            return TELEFONES.isValidNumber(numero) ? numero : null;
        } catch (NumberParseException exception) {
            return null;
        }
    }
}
