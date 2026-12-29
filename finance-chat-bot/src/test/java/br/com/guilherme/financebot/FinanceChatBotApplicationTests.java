package br.com.guilherme.financebot;

import br.com.guilherme.financebot.testsupport.PostgresDeTeste;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Sobe o contexto inteiro do Spring: pega bean faltando, propriedade ausente e entidade
 * divergente da migration. Precisa do Docker ligado. O polling e o relatório mensal ficam
 * desligados para o teste nunca falar com o Telegram.
 */
@SpringBootTest(properties = {"telegram.polling.enabled=false", "relatorio.cron=-"})
@Import(PostgresDeTeste.class)
class FinanceChatBotApplicationTests {

    @Test
    void contextLoads() {
    }
}
