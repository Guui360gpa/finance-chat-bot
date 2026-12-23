package br.com.guilherme.financebot.testsupport;

import br.com.guilherme.financebot.application.port.out.PublicadorDeEventos;
import br.com.guilherme.financebot.domain.event.EventoDeTransacao;

import java.util.ArrayList;
import java.util.List;

/** Fake de PublicadorDeEventos: só guarda o que foi publicado. */
public class PublicadorDeEventosFalso implements PublicadorDeEventos {

    private final List<EventoDeTransacao> publicados = new ArrayList<>();

    @Override
    public void publicar(EventoDeTransacao evento) {
        publicados.add(evento);
    }

    public List<EventoDeTransacao> publicados() {
        return List.copyOf(publicados);
    }
}
