package br.com.guilherme.financebot.adapter.in.telegram;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Recorte da resposta do getUpdates: só os campos que usamos. O resto do JSON é ignorado, então
 * o Telegram pode acrescentar campos sem quebrar o bot.
 */
public final class TelegramDtos {

    private TelegramDtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GetUpdatesResposta(boolean ok, List<Update> result) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Update(@JsonProperty("update_id") long updateId, Message message,
                         @JsonProperty("callback_query") CallbackQuery callbackQuery) {
    }

    /** Toque num botão inline: "from" é quem tocou e "message" é a mensagem do bot que tem o botão. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CallbackQuery(String id, From from, Message message, String data) {
    }

    /** "date" é quando a mensagem foi enviada, em segundos desde 1970 (UTC). O Telegram sempre o manda. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Message(From from, Chat chat, Long date, String text) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record From(long id,
                       @JsonProperty("first_name") String firstName,
                       @JsonProperty("last_name") String lastName) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Chat(String type) {
    }
}