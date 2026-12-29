package br.com.guilherme.financebot.domain.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class CalendarioDoRelatorioTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    private final CalendarioDoRelatorio calendario = new CalendarioDoRelatorio();

    @Test
    void noDia1As8HorasEhOMesAnterior() {
        assertThat(calendario.mesParaEnviar(Instant.parse("2026-04-01T11:00:00Z"), SAO_PAULO))
                .contains(YearMonth.of(2026, 3));
    }

    @Test
    void emJaneiroEhDezembroDoAnoAnterior() {
        assertThat(calendario.mesParaEnviar(Instant.parse("2027-01-01T11:00:00Z"), SAO_PAULO))
                .contains(YearMonth.of(2026, 12));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "2026-04-01T10:59:59Z", // 07:59:59 do dia 1
            "2026-04-01T12:00:00Z", // 09:00 do dia 1
            "2026-03-31T11:00:00Z", // 08:00 do último dia do mês
            "2026-04-02T11:00:00Z"  // 08:00 do dia 2
    })
    void foraDessaHoraNaoEnvia(String instante) {
        assertThat(calendario.mesParaEnviar(Instant.parse(instante), SAO_PAULO)).isEmpty();
    }

    /** Auckland está 13h à frente do UTC (dia 1 chega antes) e Honolulu 10h atrás. Na Índia são 5h30, no Nepal, 5h45. */
    @ParameterizedTest
    @ValueSource(strings = {"America/Sao_Paulo", "America/New_York", "Europe/Lisbon", "UTC", "Asia/Kolkata",
            "Asia/Kathmandu", "Pacific/Auckland", "Pacific/Honolulu"})
    void conferindoACadaHoraCheiaCadaFusoRecebeUmaVezSoEDoMesCerto(String fuso) {
        Instant inicio = Instant.parse("2026-03-15T00:00:00Z");

        assertThat(IntStream.range(0, 30 * 24)
                .mapToObj(horas -> inicio.plus(Duration.ofHours(horas)))
                .flatMap(agora -> calendario.mesParaEnviar(agora, ZoneId.of(fuso)).stream()))
                .containsExactly(YearMonth.of(2026, 3));
    }
}
