package br.com.guilherme.financebot.application.port.in;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MensagemRecebidaTest {

    @Test
    void nomeEhOpcional() {
        assertThat(new MensagemRecebida(1L, 999L, null, "oi", Instant.EPOCH).nome()).isNull();
    }

    @Test
    void textoEDataSaoObrigatorios() {
        assertThatThrownBy(() -> new MensagemRecebida(1L, 999L, "G", "oi", null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new MensagemRecebida(1L, 999L, "G", null, Instant.EPOCH))
                .isInstanceOf(NullPointerException.class);
    }

}