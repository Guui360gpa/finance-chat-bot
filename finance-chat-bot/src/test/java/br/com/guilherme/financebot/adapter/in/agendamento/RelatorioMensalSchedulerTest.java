package br.com.guilherme.financebot.adapter.in.agendamento;

import br.com.guilherme.financebot.application.port.in.EnviarRelatorioMensalUseCase;
import br.com.guilherme.financebot.config.AgendamentoConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.scheduling.config.CronTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/** Sobe só o agendamento, com o application.yml de verdade: sem banco e sem Telegram. */
class RelatorioMensalSchedulerTest {

    private final AtomicInteger envios = new AtomicInteger();
    private final ApplicationContextRunner contexto = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(AgendamentoConfig.class, RelatorioMensalScheduler.class)
            .withBean(EnviarRelatorioMensalUseCase.class, () -> envios::incrementAndGet);

    @Test
    void ficaAgendadoParaODia1As8Horas() {
        contexto.run(c -> assertThat(c.getBean(ScheduledTaskHolder.class).getScheduledTasks())
                .singleElement()
                .satisfies(t -> assertThat(((CronTask) t.getTask()).getExpression()).isEqualTo("0 0 8 1 * *")));
        assertThat(envios).hasValue(0);
    }

    @Test
    void horarioVazioImpedeOBotDeSubirEmVezDeDesligarOAgendamentoEmSilencio() {
        contexto.withPropertyValues("RELATORIO_CRON=").run(c -> assertThat(c).hasFailed());
    }

    @Test
    void chamaOCasoDeUso() {
        new RelatorioMensalScheduler(envios::incrementAndGet).enviarRelatorios();

        assertThat(envios).hasValue(1);
    }
}
