package br.com.guilherme.financebot.adapter.out.evento;

import br.com.guilherme.financebot.application.port.out.PublicadorDeEventos;
import br.com.guilherme.financebot.domain.event.TransacaoRegistradaEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Adapter de saída: entrega os eventos pelo mecanismo do próprio Spring, dentro do mesmo processo.
 *
 * A entrega é síncrona: um @EventListener comum roda antes de publicar() voltar, na mesma transação
 * do banco, e uma exceção dele desfaria o registro. Quem ouve deve levar isso em conta.
 */
@Component
public class SpringPublicadorDeEventos implements PublicadorDeEventos {

    private final ApplicationEventPublisher spring;

    public SpringPublicadorDeEventos(ApplicationEventPublisher spring) {
        this.spring = Objects.requireNonNull(spring, "spring não pode ser nulo");
    }

    @Override
    public void publicar(TransacaoRegistradaEvent evento) {
        spring.publishEvent(evento);
    }
}
