package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.service.CalculadoraOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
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

import static org.assertj.core.api.Assertions.assertThat;

class ConsultarImpactoNoOrcamentoTest {

    private static final String MARCO = "2026-03-10T15:00:00Z";

    private final Usuario usuario = Usuario.reconstituir(1L, 999L, "Guilherme",
            ZoneId.of("America/Sao_Paulo"), Instant.parse("2026-01-01T00:00:00Z"));
    private final CategoriaRepositoryEmMemoria categorias = new CategoriaRepositoryEmMemoria();
    private final OrcamentoRepositoryEmMemoria orcamentos = new OrcamentoRepositoryEmMemoria();
    private final TransacaoRepositoryEmMemoria transacoes = new TransacaoRepositoryEmMemoria();
    private final ConsultarImpactoNoOrcamento consultarImpacto =
            new ConsultarImpactoNoOrcamento(orcamentos, transacoes, categorias, new CalculadoraOrcamento());

    private final Categoria alimentacao = categorias.adicionar(1L, "Alimentação");
    private final Categoria lazer = categorias.adicionar(1L, "Lazer");
    private final Orcamento orcamento = orcamentos.salvar(Orcamento.novo(1L, alimentacao.getId(), Dinheiro.de("800")));

    private Transacao gravar(TipoTransacao tipo, String valor, Categoria categoria, String quando) {
        Instant momento = Instant.parse(quando);
        Transacao nova = Transacao.registrar(1L, tipo, Dinheiro.de(valor), "mercado", momento, "m", momento);
        if (categoria != null) {
            nova.categorizar(categoria.getId());
        }
        return transacoes.salvar(nova);
    }

    private Transacao gasto(String valor, String quando) {
        return gravar(TipoTransacao.DESPESA, valor, alimentacao, quando);
    }

    @Test
    void somaATransacaoComAsOutrasDoMes() {
        gasto("600", MARCO);

        ImpactoNoOrcamento impacto = consultarImpacto.consultar(usuario, gasto("40", MARCO)).orElseThrow();

        assertThat(impacto.orcamento().getId()).isEqualTo(orcamento.getId());
        assertThat(impacto.categoria()).isEqualTo(alimentacao);
        assertThat(impacto.mes()).isEqualTo(YearMonth.of(2026, 3));
        assertThat(impacto.consumo().gasto()).isEqualTo(Dinheiro.de("640"));
        assertThat(impacto.consumo().percentual()).isEqualTo(80);
    }

    @Test
    void oMesEhODaTransacaoNoFusoDoUsuario() {
        Transacao ultimoSegundoDeMarco = gasto("700", "2026-04-01T02:59:59Z"); // 23:59:59 de 31/03 em São Paulo
        Transacao meiaNoiteDeAbril = gasto("100", "2026-04-01T03:00:00Z");

        ImpactoNoOrcamento marco = consultarImpacto.consultar(usuario, ultimoSegundoDeMarco).orElseThrow();
        ImpactoNoOrcamento abril = consultarImpacto.consultar(usuario, meiaNoiteDeAbril).orElseThrow();

        assertThat(marco.mes()).isEqualTo(YearMonth.of(2026, 3));
        assertThat(marco.consumo().gasto()).isEqualTo(Dinheiro.de("700"));
        assertThat(abril.mes()).isEqualTo(YearMonth.of(2026, 4));
        assertThat(abril.consumo().gasto()).isEqualTo(Dinheiro.de("100"));
    }

    @Test
    void vazioParaReceitaSemCategoriaOuSemOrcamento() {
        assertThat(consultarImpacto.consultar(usuario, gravar(TipoTransacao.RECEITA, "900", alimentacao, MARCO))).isEmpty();
        assertThat(consultarImpacto.consultar(usuario, gravar(TipoTransacao.DESPESA, "900", null, MARCO))).isEmpty();
        assertThat(consultarImpacto.consultar(usuario, gravar(TipoTransacao.DESPESA, "900", lazer, MARCO))).isEmpty();
    }
}
