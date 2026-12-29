package br.com.guilherme.financebot.adapter.out.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class RelatorioEnviadoRepositoryAdapterTest extends RepositorioTestBase {

    private static final YearMonth DEZEMBRO = YearMonth.of(2026, 12);

    @Autowired
    private RelatorioEnviadoRepositoryAdapter relatorios;

    @Test
    void aMarcaValeSoParaAqueleUsuarioEMes() {
        Long guilherme = novoUsuario(1);
        Long joao = novoUsuario(2);
        relatorios.registrar(guilherme, DEZEMBRO);

        assertThat(relatorios.foiEnviado(guilherme, DEZEMBRO)).isTrue();
        assertThat(relatorios.foiEnviado(guilherme, DEZEMBRO.plusMonths(1))).isFalse();
        assertThat(relatorios.foiEnviado(joao, DEZEMBRO)).isFalse();
    }

    @Test
    void registrarDeNovoNaoFazNada() {
        Long guilherme = novoUsuario(1);
        relatorios.registrar(guilherme, DEZEMBRO);
        relatorios.registrar(guilherme, DEZEMBRO);

        assertThat(contar("relatorio_enviado")).isEqualTo(1);
    }
}
