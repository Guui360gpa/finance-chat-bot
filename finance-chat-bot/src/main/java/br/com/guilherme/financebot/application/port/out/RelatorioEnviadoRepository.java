package br.com.guilherme.financebot.application.port.out;

import java.time.YearMonth;

/** Porta de saída: lembra quais relatórios mensais cada usuário já recebeu, para não repeti-los. */
public interface RelatorioEnviadoRepository {

    /** @param mes o mês do relatório, e não o mês em que ele foi enviado */
    boolean foiEnviado(Long usuarioId, YearMonth mes);

    /** Registrar de novo o mesmo relatório não faz nada. */
    void registrar(Long usuarioId, YearMonth mes);
}
