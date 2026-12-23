package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.out.NotificacaoFalhouException;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.service.CalculadoraOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;
import br.com.guilherme.financebot.domain.valueobject.TipoTransacao;
import br.com.guilherme.financebot.domain.valueobject.Usuario;
import br.com.guilherme.financebot.testsupport.AlertaEnviadoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.CategoriaRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.NotificadorFalso;
import br.com.guilherme.financebot.testsupport.NotificadorForaDoAr;
import br.com.guilherme.financebot.testsupport.OrcamentoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.TransacaoRepositoryEmMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class VerificarOrcamentoServiceTest {

    private static final String MARCO = "2026-03-10T15:00:00Z";

    private final Usuario usuario = Usuario.reconstituir(1L, 999L, "Guilherme",
            ZoneId.of("America/Sao_Paulo"), Instant.parse("2026-01-01T00:00:00Z"));
    private final CategoriaRepositoryEmMemoria categorias = new CategoriaRepositoryEmMemoria();
    private final OrcamentoRepositoryEmMemoria orcamentos = new OrcamentoRepositoryEmMemoria();
    private final TransacaoRepositoryEmMemoria transacoes = new TransacaoRepositoryEmMemoria();
    private final NotificadorFalso notificador = new NotificadorFalso();
    private final AlertaEnviadoRepositoryEmMemoria alertas = new AlertaEnviadoRepositoryEmMemoria();
    private final VerificarOrcamentoService servico = new VerificarOrcamentoService(
            orcamentos, transacoes, categorias, alertas, new CalculadoraOrcamento(), notificador);

    private final Categoria alimentacao = categorias.adicionar(1L, "Alimentação");
    private final Categoria lazer = categorias.adicionar(1L, "Lazer");

    @BeforeEach
    void definirOrcamento() {
        orcamentos.salvar(Orcamento.novo(1L, alimentacao.getId(), Dinheiro.de("800")));
    }

    private Transacao gravar(TipoTransacao tipo, String valor, Categoria categoria, String quando) {
        Instant momento = Instant.parse(quando);
        Transacao nova = Transacao.registrar(1L, tipo, Dinheiro.de(valor), "mercado", momento, "m", momento);
        if (categoria != null) {
            nova.categorizar(categoria.getId());
        }
        return transacoes.salvar(nova);
    }

    private void gastar(String valor, String quando) {
        servico.verificar(usuario, gravar(TipoTransacao.DESPESA, valor, alimentacao, quando));
    }

    @Test
    void ficaEmSilencioAbaixoDe80PorCento() {
        gastar("639.99", MARCO);

        assertThat(notificador.enviados()).isEmpty();
    }

    @Test
    void avisaAoChegarEm80PorCentoSomandoOsGastosDoMes() {
        gastar("600", MARCO);
        gastar("80", MARCO);

        assertThat(notificador.enviados()).containsExactly(new NotificadorFalso.Envio(usuario,
                "Atenção: você já gastou 85% do orçamento de Alimentação de março (R$ 680,00 de R$ 800,00)."));
    }

    private List<String> mensagens() {
        return notificador.enviados().stream().map(NotificadorFalso.Envio::mensagem).toList();
    }

    @Test
    void avisaAoAtingirOLimiteExato() {
        gastar("800", MARCO);

        assertThat(mensagens()).containsExactly(
                "Você atingiu o orçamento de Alimentação de março: R$ 800,00 de R$ 800,00.");
    }

    @Test
    void cadaNivelEhAvisadoUmaVezSoNoMes() {
        gastar("640", MARCO);
        gastar("10", MARCO);
        gastar("10", MARCO);
        assertThat(mensagens()).hasSize(1);

        gastar("200", MARCO);
        gastar("10", MARCO);
        assertThat(mensagens()).hasSize(2);
        assertThat(mensagens().getLast()).isEqualTo(
                "Você passou do orçamento de Alimentação de março: R$ 860,00 de R$ 800,00.");
    }

    @Test
    void noMesSeguinteAvisaDeNovo() {
        gastar("640", MARCO);
        gastar("640", "2026-04-10T15:00:00Z");

        assertThat(mensagens()).hasSize(2);
        assertThat(mensagens().getLast()).contains("de abril");
    }

    @Test
    void quemJaSoubeDos100PorCentoNaoOuveDepoisSobreOs80() {
        Transacao grande = gravar(TipoTransacao.DESPESA, "200", alimentacao, MARCO);
        gastar("650", MARCO); // vai direto a 106%
        assertThat(mensagens()).hasSize(1);

        grande.categorizar(lazer.getId()); // sai de Alimentação, que volta para 81%
        transacoes.salvar(grande);
        gastar("5", MARCO);

        assertThat(mensagens()).hasSize(1);
    }

    @Test
    void seOTelegramFalharOProximoGastoTentaDeNovo() {
        var semTelegram = new VerificarOrcamentoService(orcamentos, transacoes, categorias, alertas,
                new CalculadoraOrcamento(), new NotificadorForaDoAr(new NotificacaoFalhouException("fora do ar")));
        semTelegram.verificar(usuario, gravar(TipoTransacao.DESPESA, "640", alimentacao, MARCO));

        gastar("10", MARCO);

        assertThat(mensagens()).hasSize(1);
    }

    @Test
    void cadaMesComecaDoZeroNoFusoDoUsuario() {
        gravar(TipoTransacao.DESPESA, "700", alimentacao, "2026-04-01T02:59:59Z"); // 31/03 às 23:59 em São Paulo

        gastar("100", "2026-04-01T03:00:00Z"); // meia-noite de 01/04 em São Paulo
        assertThat(notificador.enviados()).isEmpty();

        gastar("50", "2026-03-31T15:00:00Z");
        assertThat(notificador.enviados()).singleElement().satisfies(e ->
                assertThat(e.mensagem()).contains("93%").contains("de março (R$ 750,00"));
    }

    @Test
    void ignoraReceitaSemCategoriaEOutrasCategorias() {
        servico.verificar(usuario, gravar(TipoTransacao.RECEITA, "900", alimentacao, MARCO));
        servico.verificar(usuario, gravar(TipoTransacao.DESPESA, "900", null, MARCO));
        servico.verificar(usuario, gravar(TipoTransacao.DESPESA, "900", lazer, MARCO)); // sem orçamento

        assertThat(notificador.enviados()).isEmpty();
    }

    @Test
    void falhaDoTelegramNaoSobe() {
        var semTelegram = new VerificarOrcamentoService(orcamentos, transacoes, categorias, alertas, new CalculadoraOrcamento(),
                new NotificadorForaDoAr(new NotificacaoFalhouException("fora do ar")));

        assertThatCode(() -> semTelegram.verificar(usuario, gravar(TipoTransacao.DESPESA, "900", alimentacao, MARCO)))
                .doesNotThrowAnyException();
    }
}
