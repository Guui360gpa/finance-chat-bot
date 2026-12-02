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
    public record Update(@JsonProperty("update_id") long updateId, Message message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Message(From from, Chat chat, String text) {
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