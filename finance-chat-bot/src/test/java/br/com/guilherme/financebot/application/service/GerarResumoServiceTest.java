package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.domain.model.ResumoMensal;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.service.CalculadoraOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.GastoPorCategoria;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;
import br.com.guilherme.financebot.domain.valueobject.TipoTransacao;
import br.com.guilherme.financebot.domain.valueobject.Usuario;
import br.com.guilherme.financebot.testsupport.CategoriaRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.OrcamentoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.TransacaoRepositoryEmMemoria;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GerarResumoServiceTest {

    private static final YearMonth MARCO = YearMonth.of(2026, 3);
    private static final String DIA_10 = "2026-03-10T15:00:00Z";

    private final Usuario usuario = Usuario.reconstituir(1L, 999L, "Guilherme",
            ZoneId.of("America/Sao_Paulo"), Instant.parse("2026-01-01T00:00:00Z"));
    private final CategoriaRepositoryEmMemoria categorias = new CategoriaRepositoryEmMemoria();
    private final OrcamentoRepositoryEmMemoria orcamentos = new OrcamentoRepositoryEmMemoria();
    private final TransacaoRepositoryEmMemoria transacoes = new TransacaoRepositoryEmMemoria();
    private final GerarResumoService servico =
            new GerarResumoService(transacoes, categorias, orcamentos, new CalculadoraOrcamento());

    private final Categoria alimentacao = categorias.adicionar(1L, "Alimentação");
    private final Categoria moradia = categorias.adicionar(1L, "Moradia");
    private final Categoria lazer = categorias.adicionar(1L, "Lazer");
    private final Categoria salario = categorias.adicionar(1L, "Salário");

    private Transacao gravar(long usuarioId, TipoTransacao tipo, String valor, Categoria categoria, String quando) {
        Instant momento = Instant.parse(quando);
        Transacao nova = Transacao.registrar(usuarioId, tipo, Dinheiro.de(valor), "x", momento, "m", momento);
        if (categoria != null) {
            nova.categorizar(categoria.getId());
        }
        return transacoes.salvar(nova);
    }

    private Transacao gasto(String valor, Categoria categoria) {
        return gravar(1L, TipoTransacao.DESPESA, valor, categoria, DIA_10);
    }

    private void orcamento(Categoria categoria, String limite) {
        orcamentos.salvar(Orcamento.novo(1L, categoria.getId(), Dinheiro.de(limite)));
    }

    private ResumoMensal gerar() {
        return servico.gerar(usuario, MARCO);
    }

    /** "Moradia 1500.00": categoria e gasto de cada linha, na ordem do resumo. */
    private static List<String> linhas(ResumoMensal resumo) {
        return resumo.porCategoria().stream()
                .map(l -> l.categoria().map(Categoria::getNome).orElse("Sem categoria") + " " + l.gasto().valor())
                .toList();
    }

    @Test
    void somaReceitasEDespesasECalculaOSaldo() {
        gravar(1L, TipoTransacao.RECEITA, "5200", salario, DIA_10);
        gasto("1500", moradia);
        gasto("812.30", alimentacao);

        ResumoMensal resumo = gerar();

        assertThat(resumo.mes()).isEqualTo(MARCO);
        assertThat(resumo.receitas()).isEqualTo(Dinheiro.de("5200"));
        assertThat(resumo.despesas()).isEqualTo(Dinheiro.de("2312.30"));
        assertThat(resumo.saldo()).isEqualTo(Dinheiro.de("2887.70"));
    }

    @Test
    void agrupaOsGastosPorCategoriaDoMaiorParaOMenor() {
        gasto("30", alimentacao);
        gasto("1500", moradia);
        gasto("50", alimentacao);
        gasto("200", null);

        assertThat(linhas(gerar())).containsExactly("Moradia 1500.00", "Sem categoria 200.00", "Alimentação 80.00");
    }

    @Test
    void receitaNaoEntraNosGastosPorCategoria() {
        gravar(1L, TipoTransacao.RECEITA, "5200", salario, DIA_10);
        gravar(1L, TipoTransacao.RECEITA, "10", null, DIA_10);

        ResumoMensal resumo = gerar();

        assertThat(resumo.porCategoria()).isEmpty();
        assertThat(resumo.estaVazio()).isFalse();
    }

    @Test
    void comparaCadaCategoriaComOOrcamentoDela() {
        orcamento(alimentacao, "100");
        gasto("85", alimentacao);
        gasto("20", lazer);

        List<GastoPorCategoria> linhas = gerar().porCategoria();

        assertThat(linhas.get(0).consumo().orElseThrow().limite()).isEqualTo(Dinheiro.de("100"));
        assertThat(linhas.get(0).consumo().orElseThrow().percentual()).isEqualTo(85);
        assertThat(linhas.get(1).consumo()).isEmpty(); // Lazer não tem orçamento
    }

    @Test
    void contaAsCategoriasQueFicaramDentroDoOrcamento() {
        orcamento(alimentacao, "100");
        orcamento(moradia, "1500");
        orcamento(lazer, "200");
        gasto("100.50", alimentacao); // passou por centavos: o percentual arredondado ainda é 100
        gasto("1500", moradia);       // o limite exato ainda é dentro

        ResumoMensal resumo = gerar();

        assertThat(resumo.categoriasComOrcamento()).isEqualTo(3);
        assertThat(resumo.categoriasDentroDoOrcamento()).isEqualTo(2);
        assertThat(linhas(resumo)).endsWith("Lazer 0.00"); // tem orçamento e não gastou nada
    }

    @Test
    void oMesEhODoFusoDoUsuario() {
        gravar(1L, TipoTransacao.DESPESA, "1", lazer, "2026-03-01T02:59:59Z"); // 23:59:59 de 28/02 em São Paulo
        gravar(1L, TipoTransacao.DESPESA, "2", lazer, "2026-03-01T03:00:00Z");
        gravar(1L, TipoTransacao.DESPESA, "4", lazer, "2026-04-01T02:59:59Z");
        gravar(1L, TipoTransacao.DESPESA, "8", lazer, "2026-04-01T03:00:00Z"); // meia-noite de 01/04

        assertThat(gerar().despesas()).isEqualTo(Dinheiro.de("6"));
    }

    @Test
    void ignoraDesfeitasEOsDadosDeOutrosUsuarios() {
        Transacao desfeita = gasto("999", lazer);
        desfeita.desfazer(Instant.parse(DIA_10));
        transacoes.salvar(desfeita);
        Categoria lazerDeOutro = categorias.adicionar(2L, "Lazer");
        gravar(2L, TipoTransacao.DESPESA, "777", lazerDeOutro, DIA_10);
        orcamentos.salvar(Orcamento.novo(2L, lazerDeOutro.getId(), Dinheiro.de("50")));
        gasto("10", lazer);

        ResumoMensal resumo = gerar();

        assertThat(linhas(resumo)).containsExactly("Lazer 10.00");
        assertThat(resumo.despesas()).isEqualTo(Dinheiro.de("10"));
        assertThat(resumo.categoriasComOrcamento()).isZero();
    }

    @Test
    void mesSemTransacoesFicaVazioComTotaisZerados() {
        orcamento(lazer, "200");

        ResumoMensal resumo = gerar();

        assertThat(resumo.estaVazio()).isTrue();
        assertThat(resumo.saldo().ehZero()).isTrue();
        assertThat(resumo.categoriasDentroDoOrcamento()).isEqualTo(1);
    }
}
