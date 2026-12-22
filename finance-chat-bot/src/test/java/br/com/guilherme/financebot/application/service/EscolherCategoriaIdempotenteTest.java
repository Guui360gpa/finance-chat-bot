package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.EscolhaDeCategoria;
import br.com.guilherme.financebot.testsupport.UpdateProcessadoRepositoryEmMemoria;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EscolherCategoriaIdempotenteTest {

    @Test
    void oMesmoToqueReentregueEhIgnoradoEUmNovoToqueNao() {
        List<EscolhaDeCategoria> tratadas = new ArrayList<>();
        var casoDeUso = new EscolherCategoriaIdempotente(new UpdateProcessadoRepositoryEmMemoria(), tratadas::add);
        var primeiro = new EscolhaDeCategoria(100, 999L, 10, 3);
        var segundo = new EscolhaDeCategoria(101, 999L, 10, 3);

        casoDeUso.escolher(primeiro);
        casoDeUso.escolher(primeiro);
        casoDeUso.escolher(segundo);

        assertThat(tratadas).containsExactly(primeiro, segundo);
    }
}
