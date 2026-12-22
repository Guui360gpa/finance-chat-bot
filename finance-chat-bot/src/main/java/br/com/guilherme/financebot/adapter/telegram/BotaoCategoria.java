package br.com.guilherme.financebot.adapter.telegram;

import java.util.Objects;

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

    public BotaoCategoria {
        Objects.requireNonNull(transacaoId, "transacaoId não pode ser nulo");
        Objects.requireNonNull(categoriaId, "categoriaId não pode ser nulo");
    }

    public String paraCallbackData() {
        return PREFIXO + ":" + transacaoId + ":" + categoriaId;
    }
}
