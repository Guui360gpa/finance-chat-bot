package br.com.guilherme.financebot.adapter.in.telegram;

import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.CallbackQuery;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Chat;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.From;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Message;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Update;
import br.com.guilherme.financebot.adapter.telegram.BotaoCategoria;
import br.com.guilherme.financebot.application.port.in.EscolhaDeCategoria;
import br.com.guilherme.financebot.application.port.in.MensagemRecebida;

import java.util.Optional;

/**
 * Traduz um update do Telegram para o que a aplicação entende: uma MensagemRecebida ou uma
 * EscolhaDeCategoria (toque num botão).
 *
 * Só interessam mensagens de TEXTO e toques em chat PRIVADO: o TelegramNotificador responde para o id do
 * usuário, que só coincide com o id do chat em conversas privadas. Todo o resto (figurinhas,
 * fotos, grupos, edições) é ignorado.
 */
final class TelegramUpdateMapper {

    private TelegramUpdateMapper() {
    }

    static Optional<MensagemRecebida> paraMensagem(Update update) {
        Message mensagem = update.message();
        if (mensagem == null || mensagem.text() == null || mensagem.from() == null) {
            return Optional.empty();
        }
        if (!ehPrivado(mensagem.chat())) {
            return Optional.empty();
        }
        return Optional.of(new MensagemRecebida(
                update.updateId(), mensagem.from().id(), nomeCompleto(mensagem.from()), mensagem.text()));
    }

    static Optional<EscolhaDeCategoria> paraEscolha(Update update) {
        CallbackQuery toque = update.callbackQuery();
        if (toque == null || toque.from() == null || toque.message() == null || !ehPrivado(toque.message().chat())) {
            return Optional.empty();
        }
        // O usuário é toque.from(). O message.from() seria o próprio bot, autor da mensagem com os botões.
        return BotaoCategoria.deCallbackData(toque.data()).map(botao -> new EscolhaDeCategoria(
                update.updateId(), toque.from().id(), botao.transacaoId(), botao.categoriaId()));
    }

    private static boolean ehPrivado(Chat chat) {
        return chat != null && "private".equals(chat.type());
    }

    private static String nomeCompleto(From remetente) {
        String primeiro = remetente.firstName() == null ? "" : remetente.firstName().strip();
        String ultimo = remetente.lastName() == null ? "" : remetente.lastName().strip();
        String completo = (primeiro + " " + ultimo).strip();
        return completo.isEmpty() ? null : completo;
    }
}