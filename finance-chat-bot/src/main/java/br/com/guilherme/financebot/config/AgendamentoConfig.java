package br.com.guilherme.financebot.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Liga o agendador do Spring. Sem isto, os métodos com @Scheduled são ignorados sem nenhum aviso. */
@Configuration
@EnableScheduling
public class AgendamentoConfig {
}
