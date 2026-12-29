package br.com.guilherme.financebot.testsupport;

import br.com.guilherme.financebot.application.port.out.RelatorioEnviadoRepository;

import java.time.YearMonth;
import java.util.HashSet;
import java.util.Set;

/** Fake de RelatorioEnviadoRepository: um conjunto faz o papel da chave primária da tabela. */
public class RelatorioEnviadoRepositoryEmMemoria implements RelatorioEnviadoRepository {

    private record Relatorio(Long usuarioId, YearMonth mes) {
    }

    private final Set<Relatorio> enviados = new HashSet<>();

    @Override
    public boolean foiEnviado(Long usuarioId, YearMonth mes) {
        return enviados.contains(new Relatorio(usuarioId, mes));
    }

    @Override
    public void registrar(Long usuarioId, YearMonth mes) {
        enviados.add(new Relatorio(usuarioId, mes));
    }
}
