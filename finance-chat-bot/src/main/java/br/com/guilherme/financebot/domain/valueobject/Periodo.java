package br.com.guilherme.financebot.domain.valueobject;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Objects;

/**
 * Intervalo SEMIABERTO [inicio, fim): o início faz parte, o fim não. Assim uma transação à meia-noite
 * exata do dia 1 pertence só ao mês que começa, e nunca aparece em dois meses.
 */
public record Periodo(Instant inicio, Instant fim) {

    public Periodo {
        Objects.requireNonNull(inicio, "inicio não pode ser nulo");
        Objects.requireNonNull(fim, "fim não pode ser nulo");
        if (!inicio.isBefore(fim)) {
            throw new IllegalArgumentException("inicio deve ser antes do fim");
        }
    }

    /** O mês no calendário de quem vive neste fuso: do dia 1 até o dia 1 do mês seguinte. */
    public static Periodo doMes(YearMonth mes, ZoneId fuso) {
        Objects.requireNonNull(mes, "mes não pode ser nulo");
        Objects.requireNonNull(fuso, "fuso não pode ser nulo");
        return new Periodo(
                mes.atDay(1).atStartOfDay(fuso).toInstant(),
                mes.plusMonths(1).atDay(1).atStartOfDay(fuso).toInstant());
    }
}
