package br.com.guilherme.financebot.adapter.telegram;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class BotaoTrocarCategoriaTest {

    @Test
    void levaOIdDaTransacaoELeDeVoltaOQueEscreveu() {
        BotaoTrocarCategoria botao = new BotaoTrocarCategoria(10L);

        assertThat(botao.paraCallbackData()).isEqualTo("trocar:10");
        assertThat(BotaoTrocarCategoria.deCallbackData("trocar:10")).contains(botao);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "trocar", "trocar:", "trocar:a", "trocar:-1", "trocar:10:3", "cat:10:3", "trocar:9999999999999999999"})
    void textoQueNaoEhDesteBotaoViraVazio(String dados) {
        assertThat(BotaoTrocarCategoria.deCallbackData(dados)).isEmpty();
    }

    @Test
    void osDoisTiposDeBotaoNaoSeConfundem() {
        assertThat(BotaoCategoria.deCallbackData(new BotaoTrocarCategoria(10L).paraCallbackData())).isEmpty();
    }
}
