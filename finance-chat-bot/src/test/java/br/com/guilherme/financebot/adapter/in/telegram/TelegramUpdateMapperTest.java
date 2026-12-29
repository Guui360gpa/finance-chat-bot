package br.com.guilherme.financebot.adapter.in.telegram;

import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.CallbackQuery;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Chat;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.From;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Message;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Update;
import br.com.guilherme.financebot.application.port.in.EscolhaDeCategoria;
import br.com.guilherme.financebot.application.port.in.MensagemRecebida;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TelegramUpdateMapperTest {

    private static Update update(long id, From from, String tipoDoChat, String texto) {
        return new Update(id, new Message(from, tipoDoChat == null ? null : new Chat(tipoDoChat), 1772000000L, texto), null);
    }

    private static Update toque(From from, Message mensagem, String dados) {
        return new Update(101, null, new CallbackQuery("cb", from, mensagem, dados));
    }

    @Test
    void mensagemDeTextoEmChatPrivadoViraMensagemRecebida() {
        Update update = update(101, new From(999L, "Guilherme", "Paiva"), "private", "gastei 45 no mercado");

        assertThat(TelegramUpdateMapper.paraMensagem(update))
                .contains(new MensagemRecebida(101, 999L, "Guilherme Paiva", "gastei 45 no mercado",
                        Instant.parse("2026-02-25T06:13:20Z")));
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
        assertThat(TelegramUpdateMapper.paraMensagem(new Update(1, null, null))).isEmpty();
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

    @Test
    void toqueEmChatPrivadoViraEscolhaDeQuemTocou() {
        From bot = new From(555L, "Bot", null);
        Update update = toque(new From(999L, "G", null), new Message(bot, new Chat("private"), 1772000000L, "Qual?"), "cat:10:3");

        assertThat(TelegramUpdateMapper.paraEscolha(update)).contains(new EscolhaDeCategoria(101, 999L, 10, 3));
        assertThat(TelegramUpdateMapper.paraMensagem(update)).isEmpty();
    }

    @Test
    void ignoraToqueForaDoChatPrivadoIncompletoOuComDadosEstranhos() {
        From quem = new From(999L, "G", null);
        Message privada = new Message(null, new Chat("private"), 1772000000L, "Qual?");

        assertThat(TelegramUpdateMapper.paraEscolha(toque(quem, new Message(null, new Chat("group"), 1772000000L, "Qual?"), "cat:10:3"))).isEmpty();
        assertThat(TelegramUpdateMapper.paraPedidoDeTroca(toque(quem, new Message(null, new Chat("group"), 1772000000L, "Qual?"), "trocar:10"))).isEmpty();
        assertThat(TelegramUpdateMapper.paraEscolha(toque(quem, null, "cat:10:3"))).isEmpty();
        assertThat(TelegramUpdateMapper.paraEscolha(toque(null, privada, "cat:10:3"))).isEmpty();
        assertThat(TelegramUpdateMapper.paraEscolha(toque(quem, privada, "xyz"))).isEmpty();
        assertThat(TelegramUpdateMapper.paraEscolha(toque(quem, privada, null))).isEmpty();
        assertThat(TelegramUpdateMapper.paraEscolha(update(1, quem, "private", "oi"))).isEmpty();
    }
}
