package br.com.guilherme.financebot.domain.service;

import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.ConsumoOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.NivelAlerta;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;
import br.com.guilherme.financebot.domain.valueobject.TipoTransacao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CalculadoraOrcamentoTest {

    private static final Instant AGORA = Instant.parse("2026-03-10T15:00:00Z");
    private static final Long DONO = 1L;
    private static final Long OUTRO_USUARIO = 2L;
    private static final Long ALIMENTACAO = 10L;
    private static final Long LAZER = 20L;

    private final CalculadoraOrcamento calculadora = new CalculadoraOrcamento();
    private final Orcamento orcamento = Orcamento.novo(DONO, ALIMENTACAO, Dinheiro.de("800"));

    private static Transacao transacao(Long usuarioId, Long categoriaId, TipoTransacao tipo, String valor) {
        Transacao nova = Transacao.registrar(usuarioId, tipo, Dinheiro.de(valor), "mercado", AGORA, "original", AGORA);
        if (categoriaId != null) {
            nova.categorizar(categoriaId);
        }
        return nova;
    }

    private static Transacao gasto(String valor) {
        return transacao(DONO, ALIMENTACAO, TipoTransacao.DESPESA, valor);
    }

    @Test
    void semTransacoesOConsumoEhZeroENaoHaAlerta() {
        ConsumoOrcamento consumo = calculadora.calcular(orcamento, List.of());

        assertThat(consumo.limite()).isEqualTo(Dinheiro.de("800"));
        assertThat(consumo.gasto()).isEqualTo(Dinheiro.zero());
        assertThat(consumo.percentual()).isZero();
        assertThat(consumo.nivelAlcancado()).isEmpty();
    }

    @Test
    void somaOsGastosDaCategoria() {
        ConsumoOrcamento consumo = calculadora.calcular(orcamento, List.of(gasto("150.50"), gasto("249.50")));

        assertThat(consumo.gasto()).isEqualTo(Dinheiro.de("400"));
        assertThat(consumo.percentual()).isEqualTo(50);
    }

    @ParameterizedTest(name = "R$ {0} de R$ 800 = {1}%, alerta {2}")
    @CsvSource({
            "639.99, 79,",
            "640.00, 80, ATENCAO",
            "640.01, 80, ATENCAO",
            "799.99, 99, ATENCAO",
            "800.00, 100, LIMITE",
            "800.01, 100, LIMITE",
            "2000.00, 250, LIMITE"
    })
    void osAlertasComecamExatamenteEm80EEm100PorCento(String gasto, long percentual, NivelAlerta nivel) {
        ConsumoOrcamento consumo = calculadora.calcular(orcamento, List.of(gasto(gasto)));

        assertThat(consumo.percentual()).isEqualTo(percentual);
        assertThat(consumo.nivelAlcancado().orElse(null)).isEqualTo(nivel);
    }

    @Test
    void ignoraTransacoesDesfeitas() {
        Transacao desfeita = gasto("700");
        desfeita.desfazer(AGORA);

        ConsumoOrcamento consumo = calculadora.calcular(orcamento, List.of(gasto("100"), desfeita));

        assertThat(consumo.gasto()).isEqualTo(Dinheiro.de("100"));
        assertThat(consumo.nivelAlcancado()).isEmpty();
    }

    @Test
    void ignoraOQueNaoEhGastoDesteOrcamento() {
        ConsumoOrcamento consumo = calculadora.calcular(orcamento, List.of(
                gasto("100"),
                transacao(DONO, LAZER, TipoTransacao.DESPESA, "200"),
                transacao(DONO, null, TipoTransacao.DESPESA, "300"),
                transacao(DONO, ALIMENTACAO, TipoTransacao.RECEITA, "400"),
                transacao(OUTRO_USUARIO, ALIMENTACAO, TipoTransacao.DESPESA, "500")));

        assertThat(consumo.gasto()).isEqualTo(Dinheiro.de("100"));
    }

    @Test
    void divisaoQueNaoEhExataNaoQuebra() {
        Orcamento deTres = Orcamento.novo(DONO, ALIMENTACAO, Dinheiro.de("3"));

        assertThat(calculadora.calcular(deTres, List.of(gasto("1"))).percentual()).isEqualTo(33);
        assertThat(calculadora.calcular(deTres, List.of(gasto("2"))).percentual()).isEqualTo(66);
    }

    @Test
    void aguentaOMaiorGastoNoMenorLimite() {
        Orcamento deUmCentavo = Orcamento.novo(DONO, ALIMENTACAO, Dinheiro.de("0.01"));

        ConsumoOrcamento consumo = calculadora.calcular(deUmCentavo, List.of(gasto("9999999999.99")));

        assertThat(consumo.percentual()).isEqualTo(99_999_999_999_900L);
    }

    @Test
    void consumoRejeitaLimiteZeroEGastoNegativo() {
        assertThatThrownBy(() -> new ConsumoOrcamento(Dinheiro.zero(), Dinheiro.zero()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ConsumoOrcamento(Dinheiro.de("800"), Dinheiro.de("-1")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void oNivelAlcancadoEmCheioNaoContaComoPendente() {
        assertThat(calculadora.calcular(orcamento, List.of(gasto("639.99"))).niveisNaoAlcancados())
                .containsExactly(NivelAlerta.ATENCAO, NivelAlerta.LIMITE);
        assertThat(calculadora.calcular(orcamento, List.of(gasto("640.00"))).niveisNaoAlcancados())
                .containsExactly(NivelAlerta.LIMITE);
        assertThat(calculadora.calcular(orcamento, List.of(gasto("800.00"))).niveisNaoAlcancados()).isEmpty();
    }
}
