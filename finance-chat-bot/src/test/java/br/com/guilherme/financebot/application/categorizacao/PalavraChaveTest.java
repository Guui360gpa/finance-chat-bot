package br.com.guilherme.financebot.application.categorizacao;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class PalavraChaveTest {

    @ParameterizedTest
    @CsvSource({
            "padaria, padaria",
            "padaria do zé, padaria",
            "Açaí com granola, acai",
            "presente da mãe, presente",
            "tênis novo, tenis novo",
            "conta de celular, conta de celular",
            "material de construção pro banheiro, material de construcao"
    })
    void ficaComOAssuntoEDescartaODetalhe(String descricao, String esperada) {
        assertThat(PalavraChave.extrair(descricao)).contains(esperada);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  ", "!!!"})
    void semPalavrasNaoHaOQueAprender(String descricao) {
        assertThat(PalavraChave.extrair(descricao)).isEmpty();
    }

    @Test
    void cabeNaColunaSemCortarPalavraNoMeio() {
        assertThat(PalavraChave.extrair("abcdefghi ".repeat(10))).get().asString()
                .hasSizeLessThanOrEqualTo(60).endsWith("abcdefghi");
        assertThat(PalavraChave.extrair("a".repeat(61))).isEmpty();
    }
}
