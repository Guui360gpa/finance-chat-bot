package br.com.guilherme.financebot.domain.event;

import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.util.Objects;

/** O usuário escolheu ou trocou a categoria de uma transação que já estava registrada. */
public record TransacaoCategorizadaEvent(Usuario usuario, Transacao transacao) implements EventoDeTransacao {

    public TransacaoCategorizadaEvent {
        Objects.requireNonNull(usuario, "usuario não pode ser nulo");
        Objects.requireNonNull(transacao, "transacao não pode ser nula");
    }
}
