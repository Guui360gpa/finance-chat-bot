package br.com.guilherme.financebot.application.categorizacao;

import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.testsupport.RegraCategoriaRepositoryEmMemoria;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class RegraDoUsuarioStrategyTest {

    private static final Long GUILHERME = 1L;
    private static final Long ANA = 2L;

    private static final Categoria ALIMENTACAO = Categoria.reconstruir(10L, GUILHERME, "Alimentação");
    private static final Categoria LAZER = Categoria.reconstruir(11L, GUILHERME, "Lazer");
    private static final Categoria LAZER_DA_ANA = Categoria.reconstruir(20L, ANA, "Lazer");

    private final RegraCategoriaRepositoryEmMemoria regras = new RegraCategoriaRepositoryEmMemoria();
    private final CategorizadorStrategy regraDoUsuario = new RegraDoUsuarioStrategy(regras);

    @DisplayName("A regra \"padaria\" vale para qualquer descrição com essa palavra")
    @ParameterizedTest(name = "\"{0}\" -> Alimentação")
    @ValueSource(strings = {"padaria", "Padaria", "padaria do zé", "pão na padaria"})
    void aplicaARegraAprendida(String descricao) {
        regras.adicionar("padaria", ALIMENTACAO);

        assertThat(regraDoUsuario.categorizar(GUILHERME, descricao)).contains(ALIMENTACAO);
    }

    @DisplayName("Acentos não importam, nem na regra nem na descrição")
    @ParameterizedTest(name = "\"{0}\" -> Alimentação")
    @ValueSource(strings = {"açaí", "acai", "AÇAÍ da praça"})
    void ignoraAcentos(String descricao) {
        regras.adicionar("açaí", ALIMENTACAO);

        assertThat(regraDoUsuario.categorizar(GUILHERME, descricao)).contains(ALIMENTACAO);
    }

    @Test
    void naoCasaPedacoDePalavra() {
        regras.adicionar("bar", LAZER);

        assertThat(regraDoUsuario.categorizar(GUILHERME, "barbeiro")).isEmpty();
    }

    @Test
    void aRegraMaisEspecificaGanhaSejaQualForAOrdem() {
        regras.adicionar("bar", LAZER);
        regras.adicionar("bar do zé", ALIMENTACAO);
        regras.adicionar("cinema do shopping", LAZER);
        regras.adicionar("cinema", ALIMENTACAO);

        assertThat(regraDoUsuario.categorizar(GUILHERME, "almoço no bar do zé")).contains(ALIMENTACAO);
        assertThat(regraDoUsuario.categorizar(GUILHERME, "cinema do shopping")).contains(LAZER);
    }

    @Test
    void naoUsaARegraDeOutroUsuario() {
        regras.adicionar("padaria", LAZER_DA_ANA);

        assertThat(regraDoUsuario.categorizar(GUILHERME, "padaria")).isEmpty();
        assertThat(regraDoUsuario.categorizar(ANA, "padaria")).contains(LAZER_DA_ANA);
    }

    @DisplayName("Sem regra para a descrição, ou sem descrição, devolve vazio")
    @ParameterizedTest(name = "\"{0}\" -> vazio")
    @NullSource
    @ValueSource(strings = {"", "   ", "mercado"})
    void naoReconhece(String descricao) {
        regras.adicionar("padaria", ALIMENTACAO);

        assertThat(regraDoUsuario.categorizar(GUILHERME, descricao)).isEmpty();
    }
}
