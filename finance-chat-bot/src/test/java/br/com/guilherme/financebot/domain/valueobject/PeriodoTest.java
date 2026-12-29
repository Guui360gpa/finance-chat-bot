package br.com.guilherme.financebot.domain.valueobject;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PeriodoTest {

    @Test
    void oMesVaiDoDia1AoDia1SeguinteNoFuso() {
        Periodo marco = Periodo.doMes(YearMonth.of(2026, 3), ZoneId.of("America/Sao_Paulo"));

        assertThat(marco.inicio()).isEqualTo(Instant.parse("2026-03-01T03:00:00Z"));
        assertThat(marco.fim()).isEqualTo(Instant.parse("2026-04-01T03:00:00Z"));
    }

    @Test
    void dezembroTerminaNoAnoSeguinte() {
        Periodo dezembro = Periodo.doMes(YearMonth.of(2026, 12), ZoneId.of("America/Sao_Paulo"));

        assertThat(dezembro.fim()).isEqualTo(Instant.parse("2027-01-01T03:00:00Z"));
    }

    @Test
    void oHorarioDeVeraoMudaADiferencaParaOUtcNoMeioDoMes() {
        Periodo marco = Periodo.doMes(YearMonth.of(2026, 3), ZoneId.of("America/New_York"));

        assertThat(marco.inicio()).isEqualTo(Instant.parse("2026-03-01T05:00:00Z"));
        assertThat(marco.fim()).isEqualTo(Instant.parse("2026-04-01T04:00:00Z"));
    }

    @Test
    void recusaInicioQueNaoVemAntesDoFim() {
        Instant momento = Instant.parse("2026-03-01T03:00:00Z");

        assertThatThrownBy(() -> new Periodo(momento, momento)).isInstanceOf(IllegalArgumentException.class);
    }
}
