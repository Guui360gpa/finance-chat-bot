package br.com.guilherme.financebot.adapter.telegram;

import org.junit.jupiter.api.Test;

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
}
