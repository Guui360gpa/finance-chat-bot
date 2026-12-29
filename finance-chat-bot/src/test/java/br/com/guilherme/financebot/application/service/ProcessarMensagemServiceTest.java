package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.categorizacao.DicionarioPadraoStrategy;
import br.com.guilherme.financebot.application.parser.ComandoParser;
import br.com.guilherme.financebot.application.parser.GastoRegexParser;
import br.com.guilherme.financebot.application.parser.InterpretadorMensagem;
import br.com.guilherme.financebot.application.port.in.MensagemRecebida;
import br.com.guilherme.financebot.application.port.out.NotificacaoFalhouException;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.service.CalculadoraOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.TipoTransacao;
import br.com.guilherme.financebot.testsupport.AlertaEnviadoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.CategoriaRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.NotificadorFalso;
import br.com.guilherme.financebot.testsupport.NotificadorForaDoAr;
import br.com.guilherme.financebot.testsupport.PublicadorDeEventosFalso;
import br.com.guilherme.financebot.testsupport.OrcamentoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.RegraCategoriaRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.TransacaoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.UsuarioRepositoryEmMemoria;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class ProcessarMensagemServiceTest {

    private static final String MEIO_DIA_EM_SP = "2026-03-01T15:00:00Z"; // 12:00 em São Paulo

    private final UsuarioRepositoryEmMemoria usuarios = new UsuarioRepositoryEmMemoria();
    private final CategoriaRepositoryEmMemoria categorias = new CategoriaRepositoryEmMemoria();
    private final RegraCategoriaRepositoryEmMemoria regras = new RegraCategoriaRepositoryEmMemoria();
    private final TransacaoRepositoryEmMemoria transacoes = new TransacaoRepositoryEmMemoria();
    private final OrcamentoRepositoryEmMemoria orcamentos = new OrcamentoRepositoryEmMemoria();
    private final NotificadorFalso notificador = new NotificadorFalso();

    /** O momento em que o bot lê a mensagem. */
    private Instant agora;

    private ProcessarMensagemService servico(String instante) {
        return servico(instante, notificador);
    }

    private ProcessarMensagemService servico(String instante, NotificadorPort canal) {
        agora = Instant.parse(instante);
        Clock clock = Clock.fixed(agora, ZoneOffset.UTC);
        var consultarImpacto = new ConsultarImpactoNoOrcamento(
                orcamentos, transacoes, categorias, new CalculadoraOrcamento());
        return new ProcessarMensagemService(
                new ObterOuCriarUsuario(usuarios, categorias, clock),
                new InterpretadorMensagem(List.of(new ComandoParser(), new GastoRegexParser())),
                new RegistrarTransacaoService(transacoes, new DicionarioPadraoStrategy(categorias), categorias,
                        consultarImpacto, canal,
                        new PublicadorDeEventosFalso(), clock),
                new ConsultarExtratoDoDiaService(transacoes),
                new GerarResumoService(transacoes, categorias, orcamentos, new CalculadoraOrcamento()),
                new ListarCategoriasService(categorias, regras),
                new CriarCategoriaService(categorias),
                new DefinirOrcamentoService(categorias, orcamentos, new AlertaEnviadoRepositoryEmMemoria()),
                new DesfazerUltimaTransacaoService(transacoes, consultarImpacto,
                        new AlertaEnviadoRepositoryEmMemoria(), canal, clock),
                canal);
    }

    /** Uma mensagem lida assim que foi enviada. */
    private MensagemRecebida mensagem(String texto) {
        return mensagem(texto, agora);
    }

    private static MensagemRecebida mensagem(String texto, Instant enviadaEm) {
        return new MensagemRecebida(1L, 999L, "Guilherme", texto, enviadaEm);
    }

    private String ultimaResposta() {
        List<NotificadorFalso.Envio> enviados = notificador.enviados();
        return enviados.get(enviados.size() - 1).mensagem();
    }

    @Test
    void primeiroContatoCriaOUsuarioERegistraOGasto() {
        servico(MEIO_DIA_EM_SP).processar(mensagem("gastei 45 no mercado"));

        assertThat(usuarios.total()).isEqualTo(1);
        Long usuarioId = usuarios.buscarPorTelegramId(999L).orElseThrow().getId();
        assertThat(transacoes.todas()).singleElement().satisfies(t -> {
            assertThat(t.getUsuarioId()).isEqualTo(usuarioId);
            assertThat(t.getTipo()).isEqualTo(TipoTransacao.DESPESA);
            assertThat(t.getValor()).isEqualTo(Dinheiro.de("45.00"));
            assertThat(t.getDescricao()).isEqualTo("mercado");
            assertThat(t.getMensagemOriginal()).isEqualTo("gastei 45 no mercado");
            assertThat(t.getCategoriaId())
                    .isEqualTo(categorias.buscarPorNome(usuarioId, "Alimentação").orElseThrow().getId());
        });
        assertThat(ultimaResposta())
                .isEqualTo("Despesa registrada: R$ 45,00 (mercado) em 01/03/2026. Categoria: Alimentação.");
    }

    @Test
    void mensagensSeguintesReaproveitamOUsuario() {
        var servico = servico(MEIO_DIA_EM_SP);

        servico.processar(mensagem("gastei 45 no mercado"));
        servico.processar(mensagem("uber 23,50"));

        assertThat(usuarios.total()).isEqualTo(1);
        assertThat(transacoes.todas()).hasSize(2);
        assertThat(notificador.enviados()).hasSize(2);
    }

    @Test
    void registraReceitaQuandoHaVerboDeReceita() {
        servico(MEIO_DIA_EM_SP).processar(mensagem("recebi 3000 salário"));

        assertThat(transacoes.todas()).singleElement()
                .extracting(Transacao::getTipo).isEqualTo(TipoTransacao.RECEITA);
        assertThat(ultimaResposta()).startsWith("Receita registrada: R$ 3.000,00");
    }

    /** O bot ficou desligado na virada do ano: o Telegram guardou a mensagem e a entregou de manhã. */
    @Test
    void mensagemLidaNoDiaSeguinteFicaNoDiaEmQueFoiEnviada() {
        Instant as23h50De31 = Instant.parse("2027-01-01T02:50:00Z");
        var servico = servico("2027-01-01T12:00:00Z"); // 9h de 01/01 em São Paulo

        servico.processar(mensagem("gastei 45 no mercado", as23h50De31));
        assertThat(ultimaResposta()).contains("em 31/12/2026");
        servico.processar(mensagem("gastei 30 no cinema ontem", as23h50De31));
        assertThat(ultimaResposta()).contains("em 30/12/2026");

        assertThat(transacoes.todas()).extracting(Transacao::getOcorridaEm)
                .containsExactly(Instant.parse("2026-12-31T15:00:00Z"), Instant.parse("2026-12-30T15:00:00Z"));
    }

    @Test
    void ontemEhCalculadoNoFusoDoUsuario() {
        // Em UTC já é 01/03 02:00, mas em São Paulo ainda é 28/02 23:00: "ontem" é 27/02.
        servico("2026-03-01T02:00:00Z").processar(mensagem("paguei 89,90 na farmácia ontem"));

        assertThat(transacoes.todas()).singleElement()
                .extracting(Transacao::getOcorridaEm).isEqualTo(Instant.parse("2026-02-27T15:00:00Z"));
        assertThat(ultimaResposta()).contains("em 27/02/2026.");
    }

    @Test
    void valorSemDescricaoEhRejeitadoComAviso() {
        servico(MEIO_DIA_EM_SP).processar(mensagem("gastei 45"));

        assertThat(transacoes.todas()).isEmpty();
        assertThat(ultimaResposta()).isEqualTo(Respostas.valorSemDescricao(Dinheiro.de("45")));
    }

    @Test
    void mensagemNaoReconhecidaRecebeAjuda() {
        servico(MEIO_DIA_EM_SP).processar(mensagem("bom dia"));

        assertThat(transacoes.todas()).isEmpty();
        assertThat(ultimaResposta()).isEqualTo(Respostas.AJUDA);
    }

    @Test
    void comandoStartRecebeAjuda() {
        servico(MEIO_DIA_EM_SP).processar(mensagem("/start"));

        assertThat(ultimaResposta()).isEqualTo(Respostas.AJUDA);
    }

    @Test
    void comandoResumoMostraOMesAtual() {
        var servico = servico(MEIO_DIA_EM_SP);
        servico.processar(mensagem("/orcamento alimentação 800"));
        servico.processar(mensagem("recebi 3000 salário"));
        servico.processar(mensagem("uber 23,50"));
        servico.processar(mensagem("gastei 640 no mercado"));

        servico.processar(mensagem("/resumo"));

        assertThat(ultimaResposta()).isEqualTo("""
                Março até agora

                Receitas: R$ 3.000,00
                Despesas: R$ 663,50
                Saldo: R$ 2.336,50

                Gastos por categoria:
                - Alimentação: R$ 640,00 (80% de R$ 800,00)
                - Transporte: R$ 23,50""");
    }

    @Test
    void oMesDoResumoEhODoFusoDoUsuario() {
        // 02:00Z de 01/03 ainda é 28/02 em São Paulo; às 04:00Z já é março lá.
        servico("2026-03-01T02:00:00Z").processar(mensagem("gastei 45 no mercado"));

        servico("2026-03-01T02:30:00Z").processar(mensagem("/resumo"));
        assertThat(ultimaResposta()).startsWith("Fevereiro até agora").contains("Despesas: R$ 45,00");

        servico("2026-03-01T04:00:00Z").processar(mensagem("/resumo"));
        assertThat(ultimaResposta()).isEqualTo("Nenhuma transação registrada em março até agora.");
    }

    @Test
    void valorAcimaDoLimiteRecebeAvisoAmigavel() {
        servico(MEIO_DIA_EM_SP).processar(mensagem("gastei 99999999999 café"));

        assertThat(transacoes.todas()).isEmpty();
        assertThat(ultimaResposta()).isEqualTo(Respostas.valorAcimaDoLimite());
    }

    @Test
    void comandoHojeMostraAsTransacoesDoDiaComTotais() {
        var servico = servico(MEIO_DIA_EM_SP);
        servico.processar(mensagem("gastei 45 no mercado"));
        servico.processar(mensagem("recebi 3000 salário"));

        servico.processar(mensagem("/hoje"));

        assertThat(ultimaResposta()).isEqualTo(
                "Hoje (01/03/2026):\n"
                        + "- Despesa: R$ 45,00 (mercado)\n"
                        + "- Receita: R$ 3.000,00 (salário)\n"
                        + "\n"
                        + "Receitas: R$ 3.000,00\n"
                        + "Despesas: R$ 45,00\n"
                        + "Saldo: R$ 2.955,00");
    }

    @Test
    void comandoCategoriasListaAsPadraoJaNoPrimeiroContato() {
        servico(MEIO_DIA_EM_SP).processar(mensagem("/categorias"));

        assertThat(ultimaResposta()).startsWith("Suas categorias:\n- Alimentação\n- Transporte").endsWith("\n- Outros");
    }

    @Test
    void comandoCategoriasMostraOQueOBotAprendeu() {
        var servico = servico(MEIO_DIA_EM_SP);
        servico.processar(mensagem("/start"));
        Long usuarioId = usuarios.buscarPorTelegramId(999L).orElseThrow().getId();
        regras.adicionar("padaria", categorias.buscarPorNome(usuarioId, "Alimentação").orElseThrow());

        servico.processar(mensagem("/categorias"));

        assertThat(ultimaResposta()).contains("\n- Alimentação: padaria\n");
    }

    @Test
    void comandoCategoriasNovaCriaEElaJaApareceNaListaENosBotoes() {
        var servico = servico(MEIO_DIA_EM_SP);

        servico.processar(mensagem("/categorias nova Pets"));
        assertThat(ultimaResposta()).startsWith("Categoria Pets criada.");

        servico.processar(mensagem("/categorias"));
        assertThat(ultimaResposta()).endsWith("\n- Pets");
        servico.processar(mensagem("gastei 50 em ração"));
        assertThat(notificador.perguntas().getLast().opcoes()).extracting(Categoria::getNome).contains("Pets");
        servico.processar(mensagem("/orcamento pets 200"));
        assertThat(ultimaResposta()).isEqualTo("Orçamento de Pets: R$ 200,00 por mês.");
    }

    @Test
    void comandoCategoriasComErroExplicaENaoCriaNada() {
        var servico = servico(MEIO_DIA_EM_SP);

        servico.processar(mensagem("/categorias nova"));
        assertThat(ultimaResposta()).isEqualTo(Respostas.COMO_USAR_CATEGORIAS);
        servico.processar(mensagem("/categorias Pets"));
        assertThat(ultimaResposta()).isEqualTo(Respostas.COMO_USAR_CATEGORIAS);
        servico.processar(mensagem("/categorias nova alimentacao"));
        assertThat(ultimaResposta()).isEqualTo("Você já tem a categoria Alimentação.");
        servico.processar(mensagem("/categorias nova " + "x".repeat(51)));
        assertThat(ultimaResposta()).isEqualTo("Esse nome é longo demais. O máximo são 50 caracteres.");

        Long usuarioId = usuarios.buscarPorTelegramId(999L).orElseThrow().getId();
        assertThat(categorias.listarPorUsuario(usuarioId)).hasSize(7);
    }

    @Test
    void comandoOrcamentoDefineEDepoisAlteraOLimite() {
        var servico = servico(MEIO_DIA_EM_SP);

        servico.processar(mensagem("/orcamento alimentacao 800"));
        assertThat(ultimaResposta()).isEqualTo("Orçamento de Alimentação: R$ 800,00 por mês.");

        servico.processar(mensagem("/orcamento alimentação R$ 1.200,50"));
        assertThat(ultimaResposta()).isEqualTo("Orçamento de Alimentação alterado de R$ 800,00 para R$ 1.200,50 por mês.");

        servico.processar(mensagem("/orcamento alimentação 1200,50"));
        assertThat(ultimaResposta()).isEqualTo("Orçamento de Alimentação: R$ 1.200,50 por mês."); // nada mudou

        assertThat(orcamentos.todos()).hasSize(1);
        assertThat(transacoes.todas()).isEmpty();
    }

    @Test
    void aConfirmacaoMostraOImpactoNoOrcamento() {
        var servico = servico(MEIO_DIA_EM_SP);
        servico.processar(mensagem("/orcamento alimentação 800"));
        servico.processar(mensagem("gastei 595 no mercado"));

        servico.processar(mensagem("gastei 45 no mercado"));
        assertThat(ultimaResposta()).isEqualTo(
                "Despesa registrada: R$ 45,00 (mercado) em 01/03/2026. Categoria: Alimentação."
                        + "\n\nVocê já gastou 80% do orçamento de Alimentação de março (R$ 640,00 de R$ 800,00).");

        servico.processar(mensagem("uber 23,50")); // Transporte não tem orçamento
        assertThat(ultimaResposta()).endsWith("Categoria: Transporte.");
    }

    @Test
    void comandoDesfazerTiraDoHojeOUltimoGasto() {
        var servico = servico(MEIO_DIA_EM_SP);
        servico.processar(mensagem("gastei 45 no mercado"));
        servico.processar(mensagem("uber 23,50"));

        servico.processar(mensagem("/desfazer"));
        assertThat(ultimaResposta()).isEqualTo("Despesa desfeita: R$ 23,50 (uber) em 01/03/2026.");

        servico.processar(mensagem("/hoje"));
        assertThat(ultimaResposta()).contains("mercado").doesNotContain("uber").contains("Despesas: R$ 45,00");
    }

    @Test
    void comandoOrcamentoComErroExplicaENaoGravaNada() {
        var servico = servico(MEIO_DIA_EM_SP);

        servico.processar(mensagem("/orcamento"));
        assertThat(ultimaResposta()).isEqualTo(Respostas.COMO_USAR_ORCAMENTO);

        servico.processar(mensagem("/orcamento pets 100"));
        assertThat(ultimaResposta()).startsWith("Não encontrei essa categoria. As suas são: Alimentação, ").endsWith(", Outros.");

        servico.processar(mensagem("/orcamento lazer 99999999999"));
        assertThat(ultimaResposta()).isEqualTo(Respostas.valorAcimaDoLimite());

        assertThat(orcamentos.todos()).isEmpty();
    }

    @Test
    void comandoHojeSemTransacoesAvisaQueEstaVazio() {
        servico(MEIO_DIA_EM_SP).processar(mensagem("/hoje"));

        assertThat(ultimaResposta()).isEqualTo("Nenhuma transação registrada hoje (01/03/2026).");
    }

    @Test
    void hojeRespeitaOFusoDoUsuario() {
        // 02:00Z ainda é 28/02 em São Paulo; duas horas depois (04:00Z) já é 01/03 lá.
        servico("2026-03-01T02:00:00Z").processar(mensagem("gastei 45 no mercado"));

        servico("2026-03-01T04:00:00Z").processar(mensagem("/hoje"));

        // Pela data em UTC os dois momentos são 01/03; pelo fuso do usuário, o gasto é de ontem.
        assertThat(ultimaResposta()).isEqualTo("Nenhuma transação registrada hoje (01/03/2026).");
    }

    @Test
    void falhaAoNotificarNaoDerrubaOProcessamentoNemPerdeOGasto() {
        var telegramFora = new NotificadorForaDoAr(new NotificacaoFalhouException("telegram fora"));

        assertThatCode(() -> servico(MEIO_DIA_EM_SP, telegramFora).processar(mensagem("gastei 45 no mercado")))
                .doesNotThrowAnyException();
        assertThat(transacoes.todas()).hasSize(1);
    }
}