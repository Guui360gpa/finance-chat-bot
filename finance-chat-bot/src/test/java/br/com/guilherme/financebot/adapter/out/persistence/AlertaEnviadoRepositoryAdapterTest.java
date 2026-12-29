package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.YearMonth;

import static br.com.guilherme.financebot.domain.valueobject.NivelAlerta.ATENCAO;
import static br.com.guilherme.financebot.domain.valueobject.NivelAlerta.LIMITE;
import static org.assertj.core.api.Assertions.assertThat;

class AlertaEnviadoRepositoryAdapterTest extends RepositorioTestBase {

    private static final YearMonth MARCO = YearMonth.of(2026, 3);
    private static final YearMonth ABRIL = YearMonth.of(2026, 4);

    @Autowired
    private AlertaEnviadoRepositoryAdapter alertas;

    @Autowired
    private OrcamentoRepositoryAdapter orcamentos;

    private Long lazer;
    private Long moradia;

    @BeforeEach
    void criarOrcamentos() {
        Long guilherme = novoUsuario(1);
        lazer = novoOrcamento(guilherme, "Lazer");
        moradia = novoOrcamento(guilherme, "Moradia");
    }

    private Long novoOrcamento(Long usuarioId, String categoria) {
        Long categoriaId = novaCategoria(usuarioId, categoria).getId();
        return orcamentos.salvar(Orcamento.novo(usuarioId, categoriaId, Dinheiro.de("100.00"))).getId();
    }

    @Test
    void aMarcaValeSoParaAqueleOrcamentoMesENivel() {
        alertas.registrar(lazer, MARCO, ATENCAO);

        assertThat(alertas.foiEnviado(lazer, MARCO, ATENCAO)).isTrue();
        assertThat(alertas.foiEnviado(lazer, MARCO, LIMITE)).isFalse();
        assertThat(alertas.foiEnviado(lazer, ABRIL, ATENCAO)).isFalse();
        assertThat(alertas.foiEnviado(moradia, MARCO, ATENCAO)).isFalse();
    }

    @Test
    void registrarDeNovoNaoFazNada() {
        alertas.registrar(lazer, MARCO, ATENCAO);
        alertas.registrar(lazer, MARCO, ATENCAO);

        assertThat(contar("alerta_enviado")).isEqualTo(1);
    }

    @Test
    void esqueceSoOAlertaPedido() {
        alertas.registrar(lazer, MARCO, ATENCAO);
        alertas.registrar(lazer, MARCO, LIMITE);
        alertas.registrar(lazer, ABRIL, LIMITE);
        alertas.registrar(moradia, MARCO, LIMITE);

        alertas.esquecer(lazer, MARCO, LIMITE);

        assertThat(alertas.foiEnviado(lazer, MARCO, LIMITE)).isFalse();
        assertThat(contar("alerta_enviado")).isEqualTo(3);
    }

    @Test
    void esqueceTodosOsAlertasDeUmOrcamento() {
        alertas.registrar(lazer, MARCO, ATENCAO);
        alertas.registrar(lazer, ABRIL, LIMITE);
        alertas.registrar(moradia, MARCO, ATENCAO);

        alertas.esquecer(lazer);

        assertThat(alertas.foiEnviado(moradia, MARCO, ATENCAO)).isTrue();
        assertThat(contar("alerta_enviado")).isEqualTo(1);
    }
}
