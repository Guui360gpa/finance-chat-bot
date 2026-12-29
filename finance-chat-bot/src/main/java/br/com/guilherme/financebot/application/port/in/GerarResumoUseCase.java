package br.com.guilherme.financebot.application.port.in;

import br.com.guilherme.financebot.domain.model.ResumoMensal;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.time.YearMonth;

/** Porta de entrada: o panorama de um mês, no calendário do usuário. */
public interface GerarResumoUseCase {

    /** @param mes mês no fuso do usuário (ex.: o mês atual dele) */
    ResumoMensal gerar(Usuario usuario, YearMonth mes);
}
