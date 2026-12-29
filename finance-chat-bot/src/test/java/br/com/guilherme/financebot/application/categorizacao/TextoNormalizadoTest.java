package br.com.guilherme.financebot.application.categorizacao;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextoNormalizadoTest {

    private static boolean contem(String texto, String expressao) {
        return TextoNormalizado.de(texto).contem(TextoNormalizado.de(expressao));
    }

    @Test
    void soEncontraPalavrasInteiras() {
        assertThat(contem("Bar do Zé", "bar")).isTrue();
        assertThat(contem("barbeiro", "bar")).isFalse();
    }

    @Test
    void umaExpressaoSemPalavrasNaoEstaEmLugarNenhum() {
        assertThat(contem("mercado", "!!!")).isFalse();
        assertThat(contem("", "")).isFalse();
    }
}
