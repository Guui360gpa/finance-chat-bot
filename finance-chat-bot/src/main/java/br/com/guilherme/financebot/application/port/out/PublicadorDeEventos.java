package br.com.guilherme.financebot.application.port.out;

import br.com.guilherme.financebot.domain.event.TransacaoRegistradaEvent;

/**
 * Porta de saída: anuncia o que aconteceu para quem quiser reagir. A aplicação não sabe quem ouve
 * nem que quem entrega é o Spring.
 */
public interface PublicadorDeEventos {

    void publicar(TransacaoRegistradaEvent evento);
}
