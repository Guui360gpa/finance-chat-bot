package br.com.guilherme.financebot.application.categorizacao;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Texto pronto para comparação: minúsculo, sem acentos e com as palavras separadas por um espaço.
 * "Farmácia, remédio" vira "farmacia remedio".
 */
public record TextoNormalizado(String valor) {

    private static final Pattern ACENTOS = Pattern.compile("\\p{M}+");
    private static final Pattern SEPARADORES = Pattern.compile("[^\\p{L}\\p{N}]+");

    /** Texto nulo vira texto vazio. */
    public static TextoNormalizado de(String texto) {
        if (texto == null) {
            return new TextoNormalizado("");
        }
        // NFD separa a letra do acento ("á" vira "a" + "´"); depois é só apagar os acentos.
        String decomposto = Normalizer.normalize(texto, Normalizer.Form.NFD);
        String semAcentos = ACENTOS.matcher(decomposto).replaceAll("");
        String minusculo = semAcentos.toLowerCase(Locale.ROOT);
        return new TextoNormalizado(SEPARADORES.matcher(minusculo).replaceAll(" ").strip());
    }

    /**
     * Diz se a expressão aparece como palavra(s) inteira(s): "bar" está em "bar do ze", mas não
     * em "barbeiro". Os espaços nas pontas fazem o papel de limite de palavra.
     */
    boolean contem(TextoNormalizado expressao) {
        return !expressao.valor.isEmpty() && (" " + valor + " ").contains(" " + expressao.valor + " ");
    }

    int tamanho() {
        return valor.length();
    }
}
