package br.com.guilherme.financebot.domain.service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Optional;

/**
 * Serviço de domínio: diz se quem vive num fuso já deve ter recebido o relatório, e de qual mês.
 *
 * O dia 1 não começa ao mesmo tempo para todos: quando são 8h em Lisboa, ainda é madrugada em São Paulo.
 *
 * É um prazo, das 8h do dia 1 até o fim do dia 7, e não um momento exato. Assim o relatório ainda chega se
 * o bot estava desligado às 8h. Depois do dia 7 ele não sai mais, porque já seria notícia velha.
 * Não sabe o que já foi enviado: evitar a repetição é de quem chama.
 */
public final class CalendarioDoRelatorio {

    private static final int HORA = 8;
    private static final int ULTIMO_DIA = 7;

    /** @return o mês que acabou, ou vazio se agora está fora do prazo neste fuso */
    public Optional<YearMonth> mesParaEnviar(Instant agora, ZoneId fuso) {
        Objects.requireNonNull(agora, "agora não pode ser nulo");
        Objects.requireNonNull(fuso, "fuso não pode ser nulo");

        LocalDateTime local = LocalDateTime.ofInstant(agora, fuso);
        YearMonth mesAtual = YearMonth.from(local);
        boolean aindaNaoComecou = local.isBefore(mesAtual.atDay(1).atTime(HORA, 0));
        if (aindaNaoComecou || local.getDayOfMonth() > ULTIMO_DIA) {
            return Optional.empty();
        }
        return Optional.of(mesAtual.minusMonths(1));
    }
}
