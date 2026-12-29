package br.com.guilherme.financebot.domain.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;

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
            "2026-04-01T15:20:00Z", // 12:20 do dia 1: o bot estava desligado às 8h
            "2026-04-04T03:00:00Z", // 00:00 do dia 4: antes das 8h, mas o prazo já começou no dia 1
            "2026-04-08T02:59:59Z"  // 23:59:59 do dia 7
    })
    void atrasadoAindaEnviaAteOFimDoDia7(String instante) {
        assertThat(calendario.mesParaEnviar(Instant.parse(instante), SAO_PAULO)).contains(YearMonth.of(2026, 3));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "2026-04-01T10:59:59Z", // 07:59:59 do dia 1
            "2026-04-08T03:00:00Z", // 00:00 do dia 8
            "2026-03-31T11:00:00Z"  // 08:00 do último dia do mês
    })
    void foraDoPrazoNaoEnvia(String instante) {
        assertThat(calendario.mesParaEnviar(Instant.parse(instante), SAO_PAULO)).isEmpty();
    }

    /** O mesmo instante, em fusos diferentes: 8h do dia 1 em Lisboa. */
    @Test
    void oPrazoComecaNoFusoDeCadaUm() {
        Instant oitoEmLisboa = Instant.parse("2027-01-01T08:00:00Z");

        assertThat(calendario.mesParaEnviar(oitoEmLisboa, ZoneId.of("Europe/Lisbon"))).contains(YearMonth.of(2026, 12));
        assertThat(calendario.mesParaEnviar(oitoEmLisboa, ZoneId.of("Asia/Kolkata"))).contains(YearMonth.of(2026, 12));
        assertThat(calendario.mesParaEnviar(oitoEmLisboa, SAO_PAULO)).isEmpty();                       // 5h do dia 1
        assertThat(calendario.mesParaEnviar(oitoEmLisboa, ZoneId.of("Pacific/Honolulu"))).isEmpty(); // 22h de 31/12
    }
}
