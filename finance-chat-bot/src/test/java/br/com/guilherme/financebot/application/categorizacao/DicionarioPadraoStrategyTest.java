package br.com.guilherme.financebot.application.categorizacao;

import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.testsupport.CategoriaRepositoryEmMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DicionarioPadraoStrategyTest {

    private static final Long GUILHERME = 1L;
    private static final Long ANA = 2L;

    private final CategoriaRepositoryEmMemoria categorias = new CategoriaRepositoryEmMemoria();
    private final CategorizadorStrategy dicionario = new DicionarioPadraoStrategy(categorias);

    @BeforeEach
    void criaCategoriasDoGuilherme() {
        List.of("Alimentação", "Transporte", "Moradia", "Saúde", "Salário")
                .forEach(nome -> categorias.adicionar(GUILHERME, nome));
    }

    @DisplayName("Descrições da seção 7 do documento")
    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @CsvSource(delimiter = '|', value = {
            "mercado  | Alimentação",
            "uber     | Transporte",
            "aluguel  | Moradia",
            "farmácia | Saúde",
            "salário  | Salário"
    })
    void reconhecePalavrasDoDicionario(String descricao, String esperada) {
        assertThat(nomeDaCategoria(GUILHERME, descricao)).isEqualTo(esperada);
    }

    @DisplayName("Maiúsculas, acentos e palavras em volta não atrapalham")
    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @CsvSource(delimiter = '|', value = {
            "Mercado                | Alimentação",
            "UBER                   | Transporte",
            "farmacia               | Saúde",
            "SALARIO                | Salário",
            "mercado da esquina     | Alimentação",
            "corrida de uber        | Transporte",
            "remédio, farmácia      | Saúde"
    })
    void reconheceVariacoesDeEscrita(String descricao, String esperada) {
        assertThat(nomeDaCategoria(GUILHERME, descricao)).isEqualTo(esperada);
    }

    @Test
    @DisplayName("A expressão mais específica ganha: \"uber eats\" é comida, não transporte")
    void expressaoMaisEspecificaGanha() {
        assertThat(nomeDaCategoria(GUILHERME, "uber eats")).isEqualTo("Alimentação");
    }

    @DisplayName("Só vale a palavra inteira, não um pedaço dela")
    @ParameterizedTest(name = "\"{0}\" -> vazio")
    @ValueSource(strings = {"mercadoria", "passagem uberlândia"})
    void naoCasaPedacoDePalavra(String descricao) {
        assertThat(dicionario.categorizar(GUILHERME, descricao)).isEmpty();
    }

    @DisplayName("Descrição desconhecida ou ausente devolve vazio")
    @ParameterizedTest(name = "\"{0}\" -> vazio")
    @NullSource
    @ValueSource(strings = {"", "   ", "presente da maria"})
    void naoReconhece(String descricao) {
        assertThat(dicionario.categorizar(GUILHERME, descricao)).isEmpty();
    }

    @Test
    void devolveACategoriaDoProprioUsuario() {
        Categoria daAna = categorias.adicionar(ANA, "Alimentação");

        assertThat(dicionario.categorizar(ANA, "mercado"))
                .hasValueSatisfying(c -> assertThat(c.getId()).isEqualTo(daAna.getId()));
    }

    @Test
    void devolveVazioSeOUsuarioNaoTemACategoria() {
        // ANA não tem nenhuma categoria: o dicionário conhece "mercado", mas não há para onde apontar.
        assertThat(dicionario.categorizar(ANA, "mercado")).isEmpty();
    }

    private String nomeDaCategoria(Long usuarioId, String descricao) {
        return dicionario.categorizar(usuarioId, descricao).map(Categoria::getNome).orElse(null);
    }
}
