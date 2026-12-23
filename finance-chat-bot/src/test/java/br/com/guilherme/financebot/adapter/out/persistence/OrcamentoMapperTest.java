package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class OrcamentoMapperTest {

    @Test
    void vaiEVoltaSemPerderNada() {
        OrcamentoEntity entidade = OrcamentoMapper.paraEntidade(Orcamento.reconstruir(5L, 1L, 2L, Dinheiro.de("800.50")));
        assertThat(entidade.getLimite()).isEqualTo(new BigDecimal("800.50"));

        Orcamento deVolta = OrcamentoMapper.paraDominio(entidade);

        assertThat(deVolta.getId()).isEqualTo(5L);
        assertThat(deVolta.getUsuarioId()).isEqualTo(1L);
        assertThat(deVolta.getCategoriaId()).isEqualTo(2L);
        assertThat(deVolta.getLimite()).isEqualTo(Dinheiro.de("800.50"));
    }

    @Test
    void orcamentoNovoVaiSemId() {
        assertThat(OrcamentoMapper.paraEntidade(Orcamento.novo(1L, 2L, Dinheiro.de("800"))).getId()).isNull();
    }
}
