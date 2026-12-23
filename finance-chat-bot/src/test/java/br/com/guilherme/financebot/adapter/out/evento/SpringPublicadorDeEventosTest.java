package br.com.guilherme.financebot.adapter.out.evento;

import br.com.guilherme.financebot.domain.event.TransacaoRegistradaEvent;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.TipoTransacao;
import br.com.guilherme.financebot.domain.valueobject.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.event.EventListener;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Usa um Spring de verdade, mas só com as duas classes do teste: sem banco e sem Telegram. */
class SpringPublicadorDeEventosTest {

    static class Ouvinte {
        private final List<TransacaoRegistradaEvent> ouvidos = new ArrayList<>();

        @EventListener
        void ouvir(TransacaoRegistradaEvent evento) {
            ouvidos.add(evento);
        }
    }

    @Test
    void oEventoChegaAQuemOuve() {
        Instant agora = Instant.parse("2026-03-01T15:00:00Z");
        var evento = new TransacaoRegistradaEvent(
                Usuario.reconstituir(1L, 999L, "Guilherme", ZoneId.of("America/Sao_Paulo"), agora),
                Transacao.registrar(1L, TipoTransacao.DESPESA, Dinheiro.de("45"), "mercado", agora, "m", agora));

        try (var spring = new AnnotationConfigApplicationContext(Ouvinte.class, SpringPublicadorDeEventos.class)) {
            spring.getBean(SpringPublicadorDeEventos.class).publicar(evento);

            assertThat(spring.getBean(Ouvinte.class).ouvidos).containsExactly(evento);
        }
    }
}
