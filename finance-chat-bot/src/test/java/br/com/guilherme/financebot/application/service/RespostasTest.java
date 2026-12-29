package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.CategoriaComPalavras;
import br.com.guilherme.financebot.application.port.in.ResultadoOrcamento;
import br.com.guilherme.financebot.domain.model.Extrato;
import br.com.guilherme.financebot.domain.model.ResumoMensal;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.ConsumoOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.GastoPorCategoria;
import br.com.guilherme.financebot.domain.valueobject.TipoTransacao;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class RespostasTest {

    private static final LocalDate DIA = LocalDate.of(2026, 3, 1);

    private static Transacao transacao(TipoTransacao tipo, String valor, String descricao, String instante) {
        Instant momento = Instant.parse(instante);
        return Transacao.registrar(1L, tipo, Dinheiro.de(valor), descricao, momento, "m", momento);
    }

    @Test
    void diaSemTransacoes() {
        assertThat(Respostas.extratoDoDia(DIA, new Extrato(List.of())))
                .isEqualTo("Nenhuma transação registrada hoje (01/03/2026).");
    }

    @Test
    void diaComTransacoesListaItensETotais() {
        var extrato = new Extrato(List.of(
                transacao(TipoTransacao.DESPESA, "45", "mercado", "2026-03-01T12:00:00Z"),
                transacao(TipoTransacao.RECEITA, "3000", "salário", "2026-03-01T13:00:00Z")));

        assertThat(Respostas.extratoDoDia(DIA, extrato)).isEqualTo(
                "Hoje (01/03/2026):\n"
                        + "- Despesa: R$ 45,00 (mercado)\n"
                        + "- Receita: R$ 3.000,00 (salário)\n"
                        + "\n"
                        + "Receitas: R$ 3.000,00\n"
                        + "Despesas: R$ 45,00\n"
                        + "Saldo: R$ 2.955,00");
    }

    @Test
    void saldoNegativoEhMostradoComSinal() {
        var extrato = new Extrato(List.of(transacao(TipoTransacao.DESPESA, "80", "farmácia", "2026-03-01T12:00:00Z")));

        assertThat(Respostas.extratoDoDia(DIA, extrato)).endsWith("Saldo: -R$ 80,00");
    }

    @Test
    void transacaoSemDescricaoNaoMostraParenteses() {
        var extrato = new Extrato(List.of(transacao(TipoTransacao.DESPESA, "10", null, "2026-03-01T12:00:00Z")));

        assertThat(Respostas.extratoDoDia(DIA, extrato)).contains("\n- Despesa: R$ 10,00\n");
    }

    private static GastoPorCategoria gasto(String categoria, String valor, String limite) {
        return new GastoPorCategoria(
                Optional.ofNullable(categoria).map(nome -> Categoria.reconstruir(1L, 1L, nome)), Dinheiro.de(valor),
                Optional.ofNullable(limite).map(l -> new ConsumoOrcamento(Dinheiro.de(l), Dinheiro.de(valor))));
    }

    private static String resumo(TipoTransacao tipo, String valor, List<GastoPorCategoria> gastos) {
        var extrato = new Extrato(List.of(transacao(tipo, valor, "x", "2026-03-01T12:00:00Z")));
        return Respostas.resumoAteAgora(new ResumoMensal(YearMonth.of(2026, 3), extrato, gastos));
    }

    @Test
    void resumoMostraGastoSemCategoriaECategoriaComOrcamentoSemGasto() {
        assertThat(resumo(TipoTransacao.DESPESA, "30", List.of(gasto("Lazer", "0", "200"), gasto(null, "30", null))))
                .endsWith("Gastos por categoria:\n- Sem categoria: R$ 30,00\n- Lazer: R$ 0,00 (0% de R$ 200,00)");
    }

    @Test
    void resumoSoComReceitasNaoTemAParteDosGastos() {
        assertThat(resumo(TipoTransacao.RECEITA, "3000", List.of())).endsWith("Saldo: R$ 3.000,00");
    }

    @Test
    void resumoComMuitasCategoriasSomaAsMenoresParaCaberNoLimiteDoTelegram() {
        var enorme = gasto("c".repeat(Categoria.NOME_MAX), "9999999999.99", "0.01");
        List<GastoPorCategoria> gastos = new ArrayList<>(Collections.nCopies(20, enorme));
        gastos.add(gasto("Pets", "10", null));

        assertThat(resumo(TipoTransacao.DESPESA, "1", gastos))
                .endsWith("\n- Mais 1 categoria: R$ 10,00").hasSizeLessThanOrEqualTo(4096);

        gastos.add(gasto("Livros", "5.50", null));
        assertThat(resumo(TipoTransacao.DESPESA, "1", gastos)).endsWith("\n- Mais 2 categorias: R$ 15,50");
    }

    private static String relatorio(Extrato extrato, GastoPorCategoria... gastos) {
        return Respostas.relatorioMensal(new ResumoMensal(YearMonth.of(2026, 10), extrato, List.of(gastos)));
    }

    @Test
    void relatorioCompletoComoNoMockup() {
        var extrato = new Extrato(List.of(
                transacao(TipoTransacao.RECEITA, "5200", "salário", "2026-10-05T12:00:00Z"),
                transacao(TipoTransacao.DESPESA, "3846.40", "tudo", "2026-10-06T12:00:00Z")));

        assertThat(relatorio(extrato, gasto("Moradia", "2300", null), gasto("Alimentação", "812.30", "900"),
                gasto("Transporte", "436.10", "500"), gasto("Lazer", "298", "250"), gasto("Saúde", "0", "1200.50")))
                .isEqualTo("""
                        Relatório de outubro

                        Receitas: R$ 5.200,00
                        Despesas: R$ 3.846,40
                        Saldo: R$ 1.353,60

                        Onde o dinheiro foi:
                        - Moradia: R$ 2.300,00
                        - Alimentação: R$ 812,30 (90% de R$ 900,00)
                        - Transporte: R$ 436,10 (87% de R$ 500,00)
                        - Lazer: R$ 298,00 (119% de R$ 250,00)

                        Você ficou dentro do orçamento em 3 de 4 categorias.""");
    }

    @Test
    void balancoDosOrcamentosNoRelatorio() {
        var extrato = new Extrato(List.of(transacao(TipoTransacao.DESPESA, "30", "x", "2026-10-05T12:00:00Z")));
        var dentro = gasto("Lazer", "30", "50");
        var fora = gasto("Lazer", "30", "20");

        assertThat(relatorio(extrato, gasto("Lazer", "30", null))).endsWith("- Lazer: R$ 30,00");
        assertThat(relatorio(extrato, dentro)).endsWith("\n\nVocê ficou dentro do orçamento na única categoria que tem um.");
        assertThat(relatorio(extrato, fora)).endsWith("\n\nVocê passou do orçamento na única categoria que tem um.");
        assertThat(relatorio(extrato, dentro, dentro)).endsWith("Você ficou dentro do orçamento nas 2 categorias que têm um.");
        assertThat(relatorio(extrato, fora, fora)).endsWith("Você passou do orçamento nas 2 categorias que têm um.");
        assertThat(relatorio(extrato, dentro, fora)).endsWith("Você ficou dentro do orçamento em 1 de 2 categorias.");
    }

    @Test
    void relatorioSemNenhumaDespesaNaoTemAListaDeGastos() {
        var extrato = new Extrato(List.of(transacao(TipoTransacao.RECEITA, "900", "x", "2026-10-05T12:00:00Z")));

        assertThat(relatorio(extrato, gasto("Lazer", "0", "50"))).endsWith(
                "Saldo: R$ 900,00\n\nVocê ficou dentro do orçamento na única categoria que tem um.");
    }

    private static CategoriaComPalavras categoria(String nome, List<String> palavras) {
        return new CategoriaComPalavras(Categoria.reconstruir(1L, 1L, nome), palavras);
    }

    @Test
    void categoriasSemNadaAprendido() {
        assertThat(Respostas.categorias(List.of(categoria("Lazer", List.of()), categoria("Outros", List.of()))))
                .isEqualTo("Suas categorias:\n- Lazer\n- Outros");
        assertThat(Respostas.categorias(List.of())).isEqualTo("Você ainda não tem categorias.");
    }

    @Test
    void categoriasComPalavrasAprendidas() {
        assertThat(Respostas.categorias(List.of(
                categoria("Alimentação", List.of("acai", "padaria")), categoria("Outros", List.of()))))
                .isEqualTo("Suas categorias e as palavras que você me ensinou:\n- Alimentação: acai, padaria\n- Outros");
    }

    @Test
    void muitasPalavrasSaoResumidasParaCaberNoLimiteDoTelegram() {
        var cheia = categoria("Alimentação", Collections.nCopies(100, "a".repeat(60)));

        String resposta = Respostas.categorias(Collections.nCopies(7, cheia)); // 7 categorias padrão, no pior caso

        assertThat(resposta).endsWith(" e mais 92").hasSizeLessThanOrEqualTo(4096);
    }

    @Test
    void osAvisosSobreOValorDizemOQueFazer() {
        assertThat(Respostas.valorSemDescricao(Dinheiro.de("45")))
                .isEqualTo("Entendi o valor R$ 45,00, mas faltou a descrição. Exemplo: gastei 45 no mercado");
        assertThat(Respostas.valorAcimaDoLimite())
                .isEqualTo("Esse valor é alto demais. O máximo que consigo registrar é R$ 9.999.999.999,99.");
    }

    @Test
    void asPerguntasFuncionamSemDescricao() {
        assertThat(Respostas.perguntaCategoria(null)).isEqualTo("Não sei a categoria. Qual é a certa?");
        assertThat(Respostas.perguntaTroca(null, Optional.empty())).isEqualTo("Qual é a categoria certa?");
    }

    @Test
    void orcamentoSemNenhumaCategoriaNaoListaNada() {
        assertThat(Respostas.orcamento(new ResultadoOrcamento.CategoriaDesconhecida(List.of())))
                .isEqualTo("Você ainda não tem categorias.");
    }

    @Test
    void noLimiteExatoDaListaNadaEhResumido() {
        List<GastoPorCategoria> gastos = Collections.nCopies(
                Respostas.MAX_CATEGORIAS_NO_RESUMO, gasto("Lazer", "10", null));
        List<String> palavras = Collections.nCopies(Respostas.MAX_PALAVRAS_POR_CATEGORIA, "cinema");

        assertThat(resumo(TipoTransacao.DESPESA, "1", gastos)).doesNotContain("Mais");
        assertThat(Respostas.categorias(List.of(categoria("Lazer", palavras)))).doesNotContain("e mais");
    }
}
