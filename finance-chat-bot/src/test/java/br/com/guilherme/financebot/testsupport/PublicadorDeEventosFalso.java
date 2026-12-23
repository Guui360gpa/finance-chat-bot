package br.com.guilherme.financebot.testsupport;

import br.com.guilherme.financebot.application.port.out.PublicadorDeEventos;
import br.com.guilherme.financebot.domain.event.TransacaoRegistradaEvent;

import java.util.ArrayList;
import java.util.List;

/** Fake de PublicadorDeEventos: só guarda o que foi publicado. */
public class PublicadorDeEventosFalso implements PublicadorDeEventos {

    private final List<TransacaoRegistradaEvent> publicados = new ArrayList<>();

    @Override
    public void publicar(TransacaoRegistradaEvent evento) {
        publicados.add(evento);
    }

    public List<TransacaoRegistradaEvent> publicados() {
        return List.copyOf(publicados);
    }
}
