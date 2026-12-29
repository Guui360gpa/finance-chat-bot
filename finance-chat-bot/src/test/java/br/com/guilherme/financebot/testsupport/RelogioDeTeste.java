package br.com.guilherme.financebot.testsupport;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Objects;

/** Um Clock que só anda quando o teste manda. Assim um mês inteiro passa em milissegundos. */
public class RelogioDeTeste extends Clock {

    private Instant agora;

    public RelogioDeTeste(Instant inicio) {
        this.agora = Objects.requireNonNull(inicio);
    }

    public void irPara(Instant instante) {
        agora = Objects.requireNonNull(instante);
    }

    public void avancar(Duration tempo) {
        agora = agora.plus(tempo);
    }

    @Override
    public Instant instant() {
        return agora;
    }

    /** O bot guarda e compara instantes, e o fuso vem sempre do usuário. O deste relógio não faz diferença. */
    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId fuso) {
        throw new UnsupportedOperationException("use o fuso do usuário, e não o do relógio");
    }
}
