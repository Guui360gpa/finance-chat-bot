package br.com.guilherme.financebot.testsupport;

import br.com.guilherme.financebot.application.port.out.AlertaEnviadoRepository;
import br.com.guilherme.financebot.domain.valueobject.NivelAlerta;

import java.time.YearMonth;
import java.util.HashSet;
import java.util.Set;

/** Fake de AlertaEnviadoRepository: um conjunto faz o papel da chave primária da tabela. */
public class AlertaEnviadoRepositoryEmMemoria implements AlertaEnviadoRepository {

    private record Alerta(Long orcamentoId, YearMonth mes, NivelAlerta nivel) {
    }

    private final Set<Alerta> enviados = new HashSet<>();

    @Override
    public boolean foiEnviado(Long orcamentoId, YearMonth mes, NivelAlerta nivel) {
        return enviados.contains(new Alerta(orcamentoId, mes, nivel));
    }

    @Override
    public void registrar(Long orcamentoId, YearMonth mes, NivelAlerta nivel) {
        enviados.add(new Alerta(orcamentoId, mes, nivel));
    }

    @Override
    public void esquecer(Long orcamentoId) {
        enviados.removeIf(alerta -> alerta.orcamentoId().equals(orcamentoId));
    }

    @Override
    public void esquecer(Long orcamentoId, YearMonth mes, NivelAlerta nivel) {
        enviados.remove(new Alerta(orcamentoId, mes, nivel));
    }
}
