package br.com.guilherme.financebot.domain.event;

import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.util.Objects;

/**
 * Um fato que já aconteceu: a transação foi gravada. Por isso o nome no passado.
 *
 * É o "assunto" do padrão Observer. Quem registra a transação só anuncia o fato, sem saber quem
 * está ouvindo, então dá para acrescentar uma reação nova sem mexer no registro.
 *
 * @param usuario   o dono, para quem ouve poder avisá-lo
 * @param transacao como foi gravada, já com id. A categoria pode ser nula ("Sem categoria").
 */
public record TransacaoRegistradaEvent(Usuario usuario, Transacao transacao) implements EventoDeTransacao {

    public TransacaoRegistradaEvent {
        Objects.requireNonNull(usuario, "usuario não pode ser nulo");
        Objects.requireNonNull(transacao, "transacao não pode ser nula");
    }
}
