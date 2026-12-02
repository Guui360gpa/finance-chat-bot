package br.com.guilherme.financebot.adapter.in.telegram;

import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Chat;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.From;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Message;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Update;
import br.com.guilherme.financebot.application.port.in.MensagemRecebida;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TelegramUpdateMapperTest {

    private static Update update(long id, From from, String tipoDoChat, String texto) {
        return new Update(id, new Message(from, tipoDoChat == null ? null : new Chat(tipoDoChat), texto));
    }

    @Test
    void mensagemDeTextoEmChatPrivadoViraMensagemRecebida() {
        Update update = update(101, new From(999L, "Guilherme", "Paiva"), "private", "gastei 45 no mercado");

        assertThat(TelegramUpdateMapper.paraMensagem(update))
                .contains(new MensagemRecebida(101, 999L, "Guilherme Paiva", "gastei 45 no mercado"));
    }

    @Test
    void nomeUsaSoOPrimeiroQuandoNaoHaSobrenome() {
        Update update = update(1, new From(999L, "Guilherme", null), "private", "oi");

        assertThat(TelegramUpdateMapper.paraMensagem(update)).get()
                .extracting(MensagemRecebida::nome).isEqualTo("Guilherme");
    }

    @Test
    void semNomeNenhumOCampoFicaNulo() {
        Update update = update(1, new From(999L, null, "  "), "private", "oi");

        assertThat(TelegramUpdateMapper.paraMensagem(update)).get()
                .extracting(MensagemRecebida::nome).isNull();
    }

    @Test
    void ignoraUpdateSemTexto() {
        assertThat(TelegramUpdateMapper.paraMensagem(update(1, new From(999L, "G", null), "private", null))).isEmpty();
    }

    @Test
    void ignoraUpdateSemMensagem() {
        assertThat(TelegramUpdateMapper.paraMensagem(new Update(1, null))).isEmpty();
    }

    @Test
    void ignoraMensagensDeGrupo() {
        assertThat(TelegramUpdateMapper.paraMensagem(update(1, new From(999L, "G", null), "group", "gastei 45 x"))).isEmpty();
        assertThat(TelegramUpdateMapper.paraMensagem(update(1, new From(999L, "G", null), "supergroup", "gastei 45 x"))).isEmpty();
    }

    @Test
    void ignoraMensagemSemRemetenteOuSemChat() {
        assertThat(TelegramUpdateMapper.paraMensagem(update(1, null, "private", "oi"))).isEmpty();
        assertThat(TelegramUpdateMapper.paraMensagem(update(1, new From(999L, "G", null), null, "oi"))).isEmpty();
    }
}