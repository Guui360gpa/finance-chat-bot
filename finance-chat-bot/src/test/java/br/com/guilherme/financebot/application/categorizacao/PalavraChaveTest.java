package br.com.guilherme.financebot.application.categorizacao;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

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
    void usaADescricaoInteiraQuandoUmaRegraMaisLongaGanhariaDaCurta() {
        assertThat(PalavraChave.extrair("Lanche na padaria", List.of("padaria"))).contains("lanche na padaria");
        assertThat(PalavraChave.extrair("lanche na padaria", List.of("bar"))).contains("lanche"); // não aparece na descrição
        assertThat(PalavraChave.extrair("restaurante do bar", List.of("bar"))).contains("restaurante"); // mais curta, perde
        assertThat(PalavraChave.extrair("padaria do zé", List.of("padaria"))).contains("padaria"); // é a própria regra
    }

    @Test
    void naoPrometeUmaRegraQueNaoCabeENaoVenceria() {
        String descricao = "lanche na padaria " + "abcdefghi ".repeat(10);

        assertThat(PalavraChave.extrair(descricao, List.of("padaria"))).isEmpty();
    }

    @Test
    void cabeNaColunaSemCortarPalavraNoMeio() {
        assertThat(PalavraChave.extrair("abcdefghi ".repeat(10))).get().asString()
                .hasSizeLessThanOrEqualTo(60).endsWith("abcdefghi");
        assertThat(PalavraChave.extrair("a".repeat(61))).isEmpty();
    }
}
