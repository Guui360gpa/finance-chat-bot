package br.com.guilherme.financebot.adapter.telegram;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O que um botão de categoria carrega: qual transação e qual categoria. O Telegram guarda esse
 * texto no botão (callback_data) e o devolve quando o usuário toca nele.
 *
 * O limite é de 64 bytes, por isso vão só os ids: "cat:10:3". O prefixo diz de que tipo de botão
 * se trata, para outros tipos poderem existir depois.
 *
 * Fica fora de "in" e "out" porque os dois lados usam o mesmo formato: um escreve, o outro lê.
 */
public record BotaoCategoria(Long transacaoId, Long categoriaId) {

    private static final String PREFIXO = "cat";
    private static final Pattern FORMATO = Pattern.compile(PREFIXO + ":(\\d{1,19}):(\\d{1,19})");

    public BotaoCategoria {
        Objects.requireNonNull(transacaoId, "transacaoId não pode ser nulo");
        Objects.requireNonNull(categoriaId, "categoriaId não pode ser nulo");
    }

    public String paraCallbackData() {
        return PREFIXO + ":" + transacaoId + ":" + categoriaId;
    }

    /** O caminho de volta. Vazio se o texto não for de um botão de categoria: ele vem de fora, então pode ser qualquer coisa. */
    public static Optional<BotaoCategoria> deCallbackData(String dados) {
        Matcher partes = FORMATO.matcher(dados == null ? "" : dados);
        if (!partes.matches()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new BotaoCategoria(Long.valueOf(partes.group(1)), Long.valueOf(partes.group(2))));
        } catch (NumberFormatException e) {
            return Optional.empty(); // 19 dígitos, mas acima do maior long
        }
    }
}
