package br.com.guilherme.financebot.application.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ArgumentosCategoriasTest {

    @ParameterizedTest
    @ValueSource(strings = {"nova Pets", "NOVA Pets", "  nova   Pets  ", "nova\nPets"})
    void leONomeDepoisDeNova(String argumentos) {
        assertThat(ArgumentosCategorias.nomeDaNova(argumentos)).contains("Pets");
    }

    @Test
    void oNomePodeTerMaisDeUmaPalavra() {
        assertThat(ArgumentosCategorias.nomeDaNova("nova Casa nova")).contains("Casa nova");
    }

    @Test
    void novaSemNomeAindaEhUmPedidoParaCriar() {
        assertThat(ArgumentosCategorias.nomeDaNova("nova")).contains("");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "Pets", "novas Pets", "novaPets"})
    void oRestoNaoEhPedidoParaCriar(String argumentos) {
        assertThat(ArgumentosCategorias.nomeDaNova(argumentos)).isEmpty();
    }
}
