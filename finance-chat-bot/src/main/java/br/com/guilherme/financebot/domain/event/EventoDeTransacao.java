package br.com.guilherme.financebot.domain.event;

import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

/**
 * Algo que aconteceu com uma transação e pode mudar o consumo de um orçamento. Quem ouve este tipo
 * recebe todos os eventos abaixo; quem só se interessa por um deles pode ouvir só aquele.
 */
public sealed interface EventoDeTransacao permits TransacaoRegistradaEvent, TransacaoCategorizadaEvent {

    /** O dono, para quem ouve poder avisá-lo. */
    Usuario usuario();

    /** Como está gravada depois do que aconteceu, já com id. A categoria pode ser nula ("Sem categoria"). */
    Transacao transacao();
}
