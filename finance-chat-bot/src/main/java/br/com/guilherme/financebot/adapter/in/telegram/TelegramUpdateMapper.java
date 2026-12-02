package br.com.guilherme.financebot.adapter.in.telegram;

import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.From;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Message;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Update;
import br.com.guilherme.financebot.application.port.in.MensagemRecebida;

import java.util.Optional;

/**
 * Traduz um update do Telegram para a MensagemRecebida da aplicação.
 *
 * Só interessam mensagens de TEXTO em chat PRIVADO: o TelegramNotificador responde para o id do
 * usuário, que só coincide com o id do chat em conversas privadas. Todo o resto (figurinhas,
 * fotos, grupos, edições) é ignorado.
 */
final class TelegramUpdateMapper {

    private TelegramUpdateMapper() {
    }

    static Optional<MensagemRecebida> paraMensagem(Update update) {
        Message mensagem = update.message();
        if (mensagem == null || mensagem.text() == null || mensagem.from() == null || mensagem.chat() == null) {
            return Optional.empty();
        }
        if (!"private".equals(mensagem.chat().type())) {
            return Optional.empty();
        }
        return Optional.of(new MensagemRecebida(
                update.updateId(), mensagem.from().id(), nomeCompleto(mensagem.from()), mensagem.text()));
    }

    private static String nomeCompleto(From remetente) {
        String primeiro = remetente.firstName() == null ? "" : remetente.firstName().strip();
        String ultimo = remetente.lastName() == null ? "" : remetente.lastName().strip();
        String completo = (primeiro + " " + ultimo).strip();
        return completo.isEmpty() ? null : completo;
    }
}