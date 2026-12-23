package br.com.guilherme.financebot.application.port.out;

import br.com.guilherme.financebot.domain.valueobject.NivelAlerta;

import java.time.YearMonth;

/** Porta de saída: lembra quais alertas de orçamento já foram enviados, para não repeti-los. */
public interface AlertaEnviadoRepository {

    boolean foiEnviado(Long orcamentoId, YearMonth mes, NivelAlerta nivel);

    /** Registrar de novo o mesmo alerta não faz nada. */
    void registrar(Long orcamentoId, YearMonth mes, NivelAlerta nivel);

    /** Esquece todos os alertas do orçamento, para eles poderem ser enviados outra vez. */
    void esquecer(Long orcamentoId);

    /** Esquece só este alerta. Se ele nunca foi enviado, não faz nada. */
    void esquecer(Long orcamentoId, YearMonth mes, NivelAlerta nivel);
}
