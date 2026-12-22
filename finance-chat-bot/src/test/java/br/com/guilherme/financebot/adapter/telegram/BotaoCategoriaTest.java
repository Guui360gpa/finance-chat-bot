package br.com.guilherme.financebot.adapter.telegram;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class BotaoCategoriaTest {

    @Test
    void levaOsIdsDaTransacaoEDaCategoria() {
        assertThat(new BotaoCategoria(10L, 3L).paraCallbackData()).isEqualTo("cat:10:3");
    }

    @Test
    void cabeNoLimiteDe64BytesMesmoComOsMaioresIds() {
        String dados = new BotaoCategoria(Long.MAX_VALUE, Long.MAX_VALUE).paraCallbackData();

        assertThat(dados.getBytes(StandardCharsets.UTF_8)).hasSizeLessThanOrEqualTo(64);
    }

    @Test
    void leDeVoltaOQueEscreveu() {
        BotaoCategoria botao = new BotaoCategoria(10L, Long.MAX_VALUE);

        assertThat(BotaoCategoria.deCallbackData(botao.paraCallbackData())).contains(botao);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "cat", "cat:10", "cat:10:3:4", "cat:a:3", "cat:-1:3", "orc:10:3", "cat:9999999999999999999:3"})
    void textoQueNaoEhDeUmBotaoDeCategoriaViraVazio(String dados) {
        assertThat(BotaoCategoria.deCallbackData(dados)).isEmpty();
    }
}
