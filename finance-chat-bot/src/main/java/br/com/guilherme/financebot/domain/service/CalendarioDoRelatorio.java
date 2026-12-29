package br.com.guilherme.financebot.domain.service;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Serviço de domínio: diz se está na hora de mandar o relatório a quem vive num fuso, e de qual mês.
 *
 * O dia 1 não começa ao mesmo tempo para todos: quando são 8h em Lisboa, ainda é madrugada em São Paulo.
 */
public final class CalendarioDoRelatorio {

    static final int DIA = 1;
    static final int HORA = 8;

    /**
     * Compara a hora inteira (das 8h00 às 8h59), e não 8h00 em ponto, porque há fusos com diferença de
     * meia hora: quem confere a cada hora cheia encontra a Índia às 8h30.
     *
     * @return o mês que acabou, ou vazio se não é dia 1 às 8h neste fuso
     */
    public Optional<YearMonth> mesParaEnviar(Instant agora, ZoneId fuso) {
        Objects.requireNonNull(agora, "agora não pode ser nulo");
        Objects.requireNonNull(fuso, "fuso não pode ser nulo");

        ZonedDateTime local = agora.atZone(fuso);
        if (local.getDayOfMonth() != DIA || local.getHour() != HORA) {
            return Optional.empty();
        }
        return Optional.of(YearMonth.from(local).minusMonths(1));
    }
}
