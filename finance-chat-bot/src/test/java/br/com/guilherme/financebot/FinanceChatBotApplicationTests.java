package br.com.guilherme.financebot;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Sobe o contexto inteiro do Spring: pega bean faltando, propriedade ausente e entidade
 * divergente da migration. Precisa do Postgres no ar. O polling e o relatório mensal ficam
 * desligados para o teste nunca falar com o Telegram.
 */
@SpringBootTest(properties = {"telegram.polling.enabled=false", "relatorio.cron=-"})
class FinanceChatBotApplicationTests {

    @Test
    void contextLoads() {
    }
}
