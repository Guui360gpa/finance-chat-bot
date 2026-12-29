package br.com.guilherme.financebot;

import br.com.guilherme.financebot.adapter.in.agendamento.RelatorioMensalScheduler;
import br.com.guilherme.financebot.application.port.in.MensagemRecebida;
import br.com.guilherme.financebot.application.port.in.ProcessarMensagemUseCase;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.testsupport.NotificadorFalso;
import br.com.guilherme.financebot.testsupport.RelogioDeTeste;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.convention.TestBean;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A promessa da Etapa 4, de ponta a ponta: os gastos do mês viram um relatório que chega sozinho, uma vez.
 *
 * Como o DaMensagemAoAlertaTest, usa o Spring e o PostgreSQL de verdade, no mesmo schema separado.
 *
 * O @Scheduled olha o relógio do computador, e não o nosso Clock. Por isso o agendamento fica desligado
 * aqui, e o teste faz o papel dele: avança o relógio e chama o scheduler a cada hora. Que o Spring chama
 * mesmo o método a cada hora cheia é conferido no RelatorioMensalSchedulerTest.
 */
@SpringBootTest(properties = {
        "telegram.polling.enabled=false",
        "relatorio.cron=-",
        "spring.flyway.default-schema=" + DaMensagemAoAlertaTest.SCHEMA,
        "spring.datasource.hikari.schema=" + DaMensagemAoAlertaTest.SCHEMA
})
class DoGastoAoRelatorioTest {

    private static final long GUILHERME = 999L;
    private static final long JOAO = 888L;

    /** Uma mensagem do bot e o momento em que ela saiu. */
    private record Recebido(Instant quando, long telegramId, String mensagem) {
    }

    @TestBean
    private NotificadorPort notificador;

    @TestBean
    private Clock clock;

    static NotificadorPort notificador() {
        return new NotificadorFalso();
    }

    static Clock clock() {
        return new RelogioDeTeste(Instant.EPOCH);
    }

    @Autowired
    private ProcessarMensagemUseCase processarMensagem;

    @Autowired
    private RelatorioMensalScheduler scheduler;

    @Autowired
    private JdbcTemplate jdbc;

    private NotificadorFalso telegram;
    private RelogioDeTeste relogio;
    private long ultimoUpdate;

    @BeforeEach
    void comecarDoZero() {
        jdbc.execute("TRUNCATE %1$s.usuario, %1$s.update_processado CASCADE".formatted(DaMensagemAoAlertaTest.SCHEMA));
        telegram = (NotificadorFalso) notificador;
        relogio = (RelogioDeTeste) clock;
    }

    private void escrever(long telegramId, String quando, String texto) {
        relogio.irPara(Instant.parse(quando));
        processarMensagem.processar(new MensagemRecebida(++ultimoUpdate, telegramId, "x", texto));
    }

    /** O bot ligado entre dois momentos: o relógio anda de hora em hora, e o scheduler roda em cada uma. */
    private List<Recebido> deixarLigado(String de, String ate) {
        List<Recebido> recebidos = new ArrayList<>();
        Instant fim = Instant.parse(ate);
        for (relogio.irPara(Instant.parse(de)); relogio.instant().isBefore(fim); relogio.avancar(Duration.ofHours(1))) {
            telegram.limpar();
            scheduler.enviarRelatorios();
            telegram.enviados().forEach(envio -> recebidos.add(new Recebido(
                    relogio.instant(), envio.destinatario().getTelegramId(), envio.mensagem())));
        }
        return recebidos;
    }

    @Test
    void osGastosDoMesViramUmRelatorioNoDia1As8Horas() {
        escrever(GUILHERME, "2026-12-05T15:00:00Z", "/orcamento alimentação 1000");
        escrever(GUILHERME, "2026-12-05T15:00:00Z", "recebi 5200 salário");
        escrever(GUILHERME, "2026-12-10T15:00:00Z", "gastei 1200,50 no mercado");
        escrever(GUILHERME, "2027-01-01T02:30:00Z", "gastei 80 cinema"); // 23h30 de 31/12 em São Paulo
        escrever(GUILHERME, "2027-01-01T03:30:00Z", "gastei 40 uber");   // 0h30 de 01/01

        List<Recebido> recebidos = deixarLigado("2026-12-20T00:00:00Z", "2027-01-31T00:00:00Z");

        assertThat(recebidos).containsExactly(new Recebido(Instant.parse("2027-01-01T11:00:00Z"), GUILHERME, """
                Relatório de dezembro

                Receitas: R$ 5.200,00
                Despesas: R$ 1.280,50
                Saldo: R$ 3.919,50

                Onde o dinheiro foi:
                - Alimentação: R$ 1.200,50 (120% de R$ 1.000,00)
                - Lazer: R$ 80,00

                Você passou do orçamento na única categoria que tem um."""));
    }

    @Test
    void cadaMesTemOSeuRelatorio() {
        escrever(GUILHERME, "2026-12-10T15:00:00Z", "gastei 30 cinema");
        escrever(GUILHERME, "2027-01-10T15:00:00Z", "gastei 40 cinema");

        assertThat(deixarLigado("2026-12-31T00:00:00Z", "2027-03-10T00:00:00Z"))
                .extracting(recebido -> recebido.mensagem().lines().findFirst().orElseThrow())
                .containsExactly("Relatório de dezembro", "Relatório de janeiro"); // fevereiro não teve gastos
    }

    @Test
    void seOBotEstavaDesligadoORelatorioChegaQuandoEleVolta() {
        escrever(GUILHERME, "2026-12-10T15:00:00Z", "gastei 30 cinema");

        assertThat(deixarLigado("2027-01-03T17:00:00Z", "2027-01-05T00:00:00Z"))
                .extracting(Recebido::quando).containsExactly(Instant.parse("2027-01-03T17:00:00Z"));
    }

    @Test
    void cadaUsuarioRecebeAs8HorasDoProprioFuso() {
        escrever(GUILHERME, "2026-12-10T15:00:00Z", "gastei 30 cinema");
        escrever(JOAO, "2026-12-10T15:00:00Z", "gastei 70 cinema");
        jdbc.update("UPDATE %s.usuario SET fuso_horario = 'Europe/Lisbon' WHERE telegram_id = ?"
                .formatted(DaMensagemAoAlertaTest.SCHEMA), JOAO); // ainda não há um comando para isso

        List<Recebido> recebidos = deixarLigado("2026-12-31T00:00:00Z", "2027-01-02T00:00:00Z");

        assertThat(recebidos).extracting(Recebido::telegramId).containsExactly(JOAO, GUILHERME);
        assertThat(recebidos).extracting(Recebido::quando).containsExactly(
                Instant.parse("2027-01-01T08:00:00Z"), Instant.parse("2027-01-01T11:00:00Z"));
    }
}
