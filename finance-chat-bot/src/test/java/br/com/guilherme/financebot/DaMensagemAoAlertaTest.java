package br.com.guilherme.financebot;

import br.com.guilherme.financebot.application.port.in.EscolhaDeCategoria;
import br.com.guilherme.financebot.application.port.in.EscolherCategoriaUseCase;
import br.com.guilherme.financebot.application.port.in.MensagemRecebida;
import br.com.guilherme.financebot.application.port.in.ProcessarMensagemUseCase;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.testsupport.NotificadorFalso;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.convention.TestBean;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A promessa da Etapa 3, de ponta a ponta: a mensagem vira transação, e a transação vira alerta.
 *
 * Usa o Spring montado como em produção e um PostgreSQL de verdade. Só duas peças são trocadas: o
 * Telegram, por um fake, e o relógio, que fica parado. Aqui aparecem os erros de ligação entre as
 * peças, que os testes de cada classe não pegam: evento que ninguém ouve, commit que não acontece.
 *
 * As tabelas ficam num schema separado, só deste teste. As do bot ficam no schema public e não são
 * tocadas, mesmo que o teste rode no mesmo banco em que você usa o bot.
 */
@SpringBootTest(properties = {
        "telegram.polling.enabled=false",
        "relatorio.cron=-",
        "spring.flyway.default-schema=" + DaMensagemAoAlertaTest.SCHEMA,
        "spring.datasource.hikari.schema=" + DaMensagemAoAlertaTest.SCHEMA
})
class DaMensagemAoAlertaTest {

    static final String SCHEMA = "teste_ponta_a_ponta";

    private static final long GUILHERME = 999L;

    @TestBean
    private NotificadorPort notificador;

    @TestBean
    private Clock clock;

    static NotificadorPort notificador() {
        return new NotificadorFalso();
    }

    static Clock clock() {
        return Clock.fixed(Instant.parse("2026-03-10T15:00:00Z"), ZoneOffset.UTC);
    }

    @Autowired
    private ProcessarMensagemUseCase processarMensagem;

    @Autowired
    private EscolherCategoriaUseCase escolherCategoria;

    @Autowired
    private JdbcTemplate jdbc;

    private NotificadorFalso telegram;
    private long ultimoUpdate;

    @BeforeEach
    void comecarDoZero() {
        // O nome do schema vai escrito no comando para ele nunca alcançar as tabelas do bot. Não dá para
        // desfazer com @Transactional no teste: sem commit, o alerta não sai.
        jdbc.execute("TRUNCATE %1$s.usuario, %1$s.update_processado CASCADE".formatted(SCHEMA));
        telegram = (NotificadorFalso) notificador;
        telegram.limpar();
    }

    private void escrever(String texto) {
        entregar(++ultimoUpdate, texto);
    }

    private void entregar(long updateId, String texto) {
        processarMensagem.processar(new MensagemRecebida(updateId, GUILHERME, "Guilherme", texto));
    }

    /** O que o bot respondeu depois da última chamada deste método. */
    private List<String> respostas() {
        List<String> novas = telegram.enviados().stream().map(NotificadorFalso.Envio::mensagem).toList();
        telegram.limpar();
        return novas;
    }

    private int contar(String tabela) {
        return jdbc.queryForObject("SELECT count(*) FROM %s.%s".formatted(SCHEMA, tabela), Integer.class);
    }

    @Test
    void gastoQueChegaA80PorCentoRecebeAConfirmacaoEDepoisOAlerta() {
        escrever("/orcamento alimentação 100");
        escrever("gastei 30 no mercado");
        assertThat(respostas()).noneMatch(mensagem -> mensagem.startsWith("Atenção"));

        escrever("gastei 55 no mercado");

        assertThat(respostas()).containsExactly(
                "Despesa registrada: R$ 55,00 (mercado) em 10/03/2026. Categoria: Alimentação."
                        + "\n\nVocê já gastou 85% do orçamento de Alimentação de março (R$ 85,00 de R$ 100,00).",
                "Atenção: o orçamento de Alimentação de março já chegou a 80%.");
        assertThat(contar("transacao")).isEqualTo(2);
        assertThat(contar("alerta_enviado")).isEqualTo(1);
    }

    @Test
    void mensagemEntregueDuasVezesGeraUmaTransacaoEUmAlerta() {
        escrever("/orcamento alimentação 100");
        respostas();

        entregar(50, "gastei 85 no mercado");
        entregar(50, "gastei 85 no mercado");

        assertThat(respostas()).hasSize(2); // a confirmação e o alerta
        assertThat(contar("transacao")).isEqualTo(1);
    }

    @Test
    void cadaNivelAvisaUmaVezEVoltaAAvisarDepoisDoDesfazer() {
        escrever("/orcamento alimentação 100");
        escrever("gastei 85 no mercado");
        escrever("gastei 5 no mercado");
        assertThat(respostas()).filteredOn(mensagem -> mensagem.startsWith("Atenção")).hasSize(1);

        escrever("gastei 20 no mercado");
        assertThat(respostas()).last().isEqualTo("Atenção: o orçamento de Alimentação de março acabou.");

        escrever("/desfazer");
        assertThat(respostas()).singleElement().asString().contains("90%");

        escrever("gastei 20 no mercado");
        assertThat(respostas()).last().isEqualTo("Atenção: o orçamento de Alimentação de março acabou.");
    }

    @Test
    void escolherACategoriaNoBotaoTambemPodeDispararOAlerta() {
        escrever("/orcamento lazer 100");
        escrever("gastei 90 xpto");
        NotificadorFalso.Pergunta pergunta = telegram.perguntas().getLast();
        long lazer = pergunta.opcoes().stream()
                .filter(categoria -> categoria.getNome().equals("Lazer")).findFirst().orElseThrow().getId();
        assertThat(respostas()).noneMatch(mensagem -> mensagem.startsWith("Atenção"));

        escolherCategoria.escolher(
                new EscolhaDeCategoria(++ultimoUpdate, GUILHERME, pergunta.transacaoId(), lazer));

        assertThat(respostas()).last().isEqualTo("Atenção: o orçamento de Lazer de março já chegou a 80%.");
    }
}
