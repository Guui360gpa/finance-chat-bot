package br.com.guilherme.financebot.adapter.in.agendamento;

import br.com.guilherme.financebot.application.port.in.EnviarRelatorioMensalUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Adapter de entrada: aqui quem chama a aplicação é o relógio, e não o Telegram.
 *
 * O horário vem de relatorio.cron (application.yml). Os seis campos são segundo, minuto, hora, dia do
 * mês, mês e dia da semana. O fuso é fixo porque sem ele valeria o do servidor, que costuma ser UTC.
 *
 * O Spring não recupera um horário perdido: se o bot estiver desligado nessa hora, nada é enviado.
 */
@Component
public class RelatorioMensalScheduler {

    private final EnviarRelatorioMensalUseCase enviarRelatorio;

    public RelatorioMensalScheduler(EnviarRelatorioMensalUseCase enviarRelatorio) {
        this.enviarRelatorio = Objects.requireNonNull(enviarRelatorio, "enviarRelatorio não pode ser nulo");
    }

    @Scheduled(cron = "${relatorio.cron}", zone = "America/Sao_Paulo")
    public void enviarRelatorios() {
        enviarRelatorio.enviar();
    }
}
