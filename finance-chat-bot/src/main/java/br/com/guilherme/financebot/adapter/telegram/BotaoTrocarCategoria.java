package br.com.guilherme.financebot.adapter.telegram;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O que o botão "Trocar categoria" carrega: só a transação, no formato "trocar:10". A categoria nova
 * vem no toque seguinte, num BotaoCategoria. O prefixo diferente é o que separa os dois tipos.
 */
public record BotaoTrocarCategoria(Long transacaoId) {

    private static final String PREFIXO = "trocar";
    private static final Pattern FORMATO = Pattern.compile(PREFIXO + ":(\\d{1,19})");

    public BotaoTrocarCategoria {
        Objects.requireNonNull(transacaoId, "transacaoId não pode ser nulo");
    }

    public String paraCallbackData() {
        return PREFIXO + ":" + transacaoId;
    }

    /** O caminho de volta. Vazio se o texto não for deste tipo de botão. */
    public static Optional<BotaoTrocarCategoria> deCallbackData(String dados) {
        Matcher partes = FORMATO.matcher(dados == null ? "" : dados);
        if (!partes.matches()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new BotaoTrocarCategoria(Long.valueOf(partes.group(1))));
        } catch (NumberFormatException e) {
            return Optional.empty(); // 19 dígitos, mas acima do maior long
        }
    }
}
