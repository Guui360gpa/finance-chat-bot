package br.com.guilherme.financebot.adapter.in.agendamento;

import br.com.guilherme.financebot.application.port.in.EnviarRelatorioMensalUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Adapter de entrada: aqui quem chama a aplicação é o relógio, e não o Telegram.
 *
 * O horário vem de relatorio.cron (application.yml). Os seis campos são segundo, minuto, hora, dia do
 * mês, mês e dia da semana. Roda a cada hora cheia, todos os dias, porque o dia 1 às 8h chega em momentos
 * diferentes para cada fuso. Quem confere se está na hora de cada usuário é o caso de uso.
 *
 * O Spring não recupera um horário perdido, mas não faz falta: se o bot estava desligado, a próxima hora
 * cheia encontra o relatório ainda não enviado e o manda.
 */
@Component
public class RelatorioMensalScheduler {

    private final EnviarRelatorioMensalUseCase enviarRelatorio;

    public RelatorioMensalScheduler(EnviarRelatorioMensalUseCase enviarRelatorio) {
        this.enviarRelatorio = Objects.requireNonNull(enviarRelatorio, "enviarRelatorio não pode ser nulo");
    }

    @Scheduled(cron = "${relatorio.cron}")
    public void enviarRelatorios() {
        enviarRelatorio.enviar();
    }
}
