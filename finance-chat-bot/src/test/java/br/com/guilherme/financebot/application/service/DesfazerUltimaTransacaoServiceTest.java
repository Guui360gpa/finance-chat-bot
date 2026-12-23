package br.com.guilherme.financebot.application.service;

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
import br.com.guilherme.financebot.testsupport.OrcamentoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.TransacaoRepositoryEmMemoria;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DesfazerUltimaTransacaoServiceTest {

    private static final Instant AGORA = Instant.parse("2026-03-10T15:00:00Z");
    private static final Instant ONTEM = Instant.parse("2026-03-09T15:00:00Z");

    private final Usuario usuario = Usuario.reconstituir(1L, 999L, "Guilherme", ZoneId.of("America/Sao_Paulo"), ONTEM);
    private final TransacaoRepositoryEmMemoria transacoes = new TransacaoRepositoryEmMemoria();
    private final CategoriaRepositoryEmMemoria categorias = new CategoriaRepositoryEmMemoria();
    private final OrcamentoRepositoryEmMemoria orcamentos = new OrcamentoRepositoryEmMemoria();
    private final NotificadorFalso notificador = new NotificadorFalso();
    private final AlertaEnviadoRepositoryEmMemoria alertas = new AlertaEnviadoRepositoryEmMemoria();
    private final ConsultarImpactoNoOrcamento consultarImpacto =
            new ConsultarImpactoNoOrcamento(orcamentos, transacoes, categorias, new CalculadoraOrcamento());
    private final VerificarOrcamentoService verificarOrcamento =
            new VerificarOrcamentoService(consultarImpacto, alertas, notificador);
    private final DesfazerUltimaTransacaoService servico = new DesfazerUltimaTransacaoService(transacoes,
            consultarImpacto, alertas, notificador, Clock.fixed(AGORA, ZoneOffset.UTC));

    private Transacao registrar(long usuarioId, TipoTransacao tipo, String valor, String descricao, Instant quando) {
        return transacoes.salvar(Transacao.registrar(usuarioId, tipo, Dinheiro.de(valor), descricao, quando, "m", AGORA));
    }

    private Transacao gravada(Transacao transacao) {
        return transacoes.buscarPorId(transacao.getUsuarioId(), transacao.getId()).orElseThrow();
    }

    private String ultimaResposta() {
        return notificador.enviados().getLast().mensagem();
    }

    @Test
    void marcaAUltimaComoDesfeitaSemApagar() {
        Transacao mercado = registrar(1L, TipoTransacao.DESPESA, "45", "mercado", AGORA);
        Transacao salario = registrar(1L, TipoTransacao.RECEITA, "3000", "salário", AGORA);

        servico.desfazer(usuario);

        assertThat(gravada(salario).getDesfeitaEm()).isEqualTo(AGORA);
        assertThat(gravada(mercado).ehDesfeita()).isFalse();
        assertThat(transacoes.todas()).hasSize(2);
        assertThat(ultimaResposta()).isEqualTo("Receita desfeita: R$ 3.000,00 (salário) em 10/03/2026.");
    }

    @Test
    void ultimaEhAQueFoiRegistradaPorUltimoENaoADeDataMaisRecente() {
        Transacao deHoje = registrar(1L, TipoTransacao.DESPESA, "45", "mercado", AGORA);
        Transacao deOntem = registrar(1L, TipoTransacao.DESPESA, "20", "uber", ONTEM);

        servico.desfazer(usuario);

        assertThat(gravada(deOntem).ehDesfeita()).isTrue();
        assertThat(gravada(deHoje).ehDesfeita()).isFalse();
        assertThat(ultimaResposta()).endsWith("(uber) em 09/03/2026.");
    }

    @Test
    void repetirDesfazAAnteriorAteNaoSobrarNenhuma() {
        registrar(1L, TipoTransacao.DESPESA, "45", "mercado", AGORA);
        registrar(1L, TipoTransacao.DESPESA, "20", null, AGORA);

        servico.desfazer(usuario);
        assertThat(ultimaResposta()).isEqualTo("Despesa desfeita: R$ 20,00 em 10/03/2026.");
        servico.desfazer(usuario);
        assertThat(ultimaResposta()).contains("mercado");
        servico.desfazer(usuario);
        assertThat(ultimaResposta()).isEqualTo(Respostas.NADA_PARA_DESFAZER);
    }

    @Test
    void naoDesfazADeOutraPessoa() {
        Transacao doOutro = registrar(2L, TipoTransacao.DESPESA, "45", "mercado", AGORA);

        servico.desfazer(usuario);

        assertThat(gravada(doOutro).ehDesfeita()).isFalse();
        assertThat(ultimaResposta()).isEqualTo(Respostas.NADA_PARA_DESFAZER);
    }

    @Test
    void mostraComoFicouOOrcamentoSemOGastoDesfeito() {
        Categoria alimentacao = categorias.adicionar(1L, "Alimentação");
        orcamentos.salvar(Orcamento.novo(1L, alimentacao.getId(), Dinheiro.de("100")));
        for (String valor : new String[]{"30", "60"}) {
            Transacao gasto = registrar(1L, TipoTransacao.DESPESA, valor, "mercado", AGORA);
            gasto.categorizar(alimentacao.getId());
            transacoes.salvar(gasto);
        }

        servico.desfazer(usuario);

        assertThat(ultimaResposta()).isEqualTo("Despesa desfeita: R$ 60,00 (mercado) em 10/03/2026."
                + "\n\nVocê já gastou 30% do orçamento de Alimentação de março (R$ 30,00 de R$ 100,00).");
    }

    /** Alimentação com limite de R$ 100, para o valor do gasto ser também o percentual. */
    private Categoria alimentacaoComLimiteDe100() {
        Categoria alimentacao = categorias.adicionar(1L, "Alimentação");
        orcamentos.salvar(Orcamento.novo(1L, alimentacao.getId(), Dinheiro.de("100")));
        return alimentacao;
    }

    /** Grava o gasto e verifica o orçamento, como acontece quando uma mensagem chega. */
    private void gastar(Categoria categoria, String valor, Instant quando) {
        Transacao gasto = registrar(1L, TipoTransacao.DESPESA, valor, "mercado", quando);
        gasto.categorizar(categoria.getId());
        verificarOrcamento.verificar(usuario, transacoes.salvar(gasto));
    }

    private List<String> alertasRecebidos() {
        return notificador.enviados().stream().map(NotificadorFalso.Envio::mensagem)
                .filter(mensagem -> mensagem.startsWith("Atenção")).toList();
    }

    @Test
    void avisaDeNovoSeOGastoDesfeitoTinhaCausadoOAlerta() {
        Categoria alimentacao = alimentacaoComLimiteDe100();
        gastar(alimentacao, "30", AGORA);
        gastar(alimentacao, "55", AGORA);
        assertThat(alertasRecebidos()).hasSize(1);

        servico.desfazer(usuario); // volta para 30%
        assertThat(alertasRecebidos()).hasSize(1); // desfazer nunca dispara alerta

        gastar(alimentacao, "50", AGORA);
        assertThat(alertasRecebidos()).hasSize(2).last().asString().endsWith("já chegou a 80%.");
    }

    @Test
    void naoRepeteOAlertaDoNivelQueContinuaAlcancado() {
        Categoria alimentacao = alimentacaoComLimiteDe100();
        gastar(alimentacao, "85", AGORA);
        gastar(alimentacao, "20", AGORA);
        assertThat(alertasRecebidos()).hasSize(2);

        servico.desfazer(usuario); // de 105% para 85%: o aviso de 80% continua valendo, o de 100% não

        gastar(alimentacao, "5", AGORA);
        assertThat(alertasRecebidos()).hasSize(2);
        gastar(alimentacao, "10", AGORA);
        assertThat(alertasRecebidos()).hasSize(3).last().asString().endsWith("acabou.");
    }

    @Test
    void naoEsqueceOsAlertasDosOutrosMeses() {
        Categoria alimentacao = alimentacaoComLimiteDe100();
        Instant fevereiro = Instant.parse("2026-02-10T15:00:00Z");
        gastar(alimentacao, "85", fevereiro);
        gastar(alimentacao, "85", AGORA);

        servico.desfazer(usuario); // o de março

        gastar(alimentacao, "5", fevereiro);
        assertThat(alertasRecebidos()).hasSize(2);
    }
}
