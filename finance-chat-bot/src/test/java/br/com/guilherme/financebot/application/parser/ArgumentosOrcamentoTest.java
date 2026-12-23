package br.com.guilherme.financebot.application.parser;

import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ArgumentosOrcamentoTest {

    @ParameterizedTest(name = "\"{0}\" -> {1}, {2}")
    @CsvSource(delimiter = '|', value = {
            "alimentação 800            | alimentação | 800",
            "alimentação R$ 1.200,50    | alimentação | 1200.50",
            "alimentação r$800          | alimentação | 800",
            "Animais de estimação 150   | Animais de estimação | 150",
            "categoria 2 300            | categoria 2 | 300"
    })
    void separaACategoriaDoLimite(String argumentos, String categoria, String limite) {
        assertThat(ArgumentosOrcamento.interpretar(argumentos))
                .contains(new ArgumentosOrcamento(categoria, Dinheiro.de(limite)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "alimentação", "800", "800 alimentação", "alimentação 0", "alimentação -800",
            "alimentação 800.5", "alimentação oitocentos"})
    void recusaOQueNaoTemCategoriaEUmLimiteValido(String argumentos) {
        assertThat(ArgumentosOrcamento.interpretar(argumentos)).isEmpty();
    }
}
