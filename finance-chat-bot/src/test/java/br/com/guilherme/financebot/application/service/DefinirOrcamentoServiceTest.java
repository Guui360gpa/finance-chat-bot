package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.DefinirOrcamentoComando;
import br.com.guilherme.financebot.application.port.in.ResultadoOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.NivelAlerta;
import br.com.guilherme.financebot.domain.valueobject.Usuario;
import br.com.guilherme.financebot.testsupport.AlertaEnviadoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.CategoriaRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.OrcamentoRepositoryEmMemoria;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DefinirOrcamentoServiceTest {

    private final Usuario usuario = Usuario.reconstituir(1L, 999L, "Guilherme",
            ZoneId.of("America/Sao_Paulo"), Instant.parse("2026-01-01T00:00:00Z"));
    private final CategoriaRepositoryEmMemoria categorias = new CategoriaRepositoryEmMemoria();
    private final OrcamentoRepositoryEmMemoria orcamentos = new OrcamentoRepositoryEmMemoria();
    private final AlertaEnviadoRepositoryEmMemoria alertas = new AlertaEnviadoRepositoryEmMemoria();
    private final DefinirOrcamentoService servico = new DefinirOrcamentoService(categorias, orcamentos, alertas);

    private final Categoria doOutro = categorias.adicionar(2L, "Pets");
    private final Categoria alimentacao = categorias.adicionar(1L, "Alimentação");
    private final Categoria lazer = categorias.adicionar(1L, "Lazer");

    private ResultadoOrcamento definir(String categoria, String limite) {
        return servico.definir(new DefinirOrcamentoComando(usuario, categoria, Dinheiro.de(limite)));
    }

    @Test
    void criaOOrcamentoDaCategoria() {
        assertThat(definir("Alimentação", "800"))
                .isEqualTo(new ResultadoOrcamento.Definido(alimentacao, Dinheiro.de("800"), Optional.empty()));

        assertThat(orcamentos.todos()).singleElement().satisfies(o -> {
            assertThat(o.getUsuarioId()).isEqualTo(1L);
            assertThat(o.getCategoriaId()).isEqualTo(alimentacao.getId());
            assertThat(o.getLimite()).isEqualTo(Dinheiro.de("800"));
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"alimentação", "alimentacao", "ALIMENTAÇÃO", " Alimentação "})
    void naoLigaParaMaiusculasEAcentos(String nome) {
        assertThat(definir(nome, "800")).isInstanceOf(ResultadoOrcamento.Definido.class);
    }

    @Test
    void definirDeNovoAlteraOMesmoOrcamento() {
        definir("alimentação", "800");
        Long id = orcamentos.todos().getFirst().getId();

        assertThat(definir("alimentação", "1000")).isEqualTo(new ResultadoOrcamento.Definido(
                alimentacao, Dinheiro.de("1000"), Optional.of(Dinheiro.de("800"))));

        assertThat(orcamentos.todos()).singleElement().satisfies(o -> {
            assertThat(o.getId()).isEqualTo(id);
            assertThat(o.getLimite()).isEqualTo(Dinheiro.de("1000"));
        });
    }

    @Test
    void limiteNovoEsqueceOsAlertasSoDaqueleOrcamento() {
        YearMonth marco = YearMonth.of(2026, 3);
        definir("alimentação", "800");
        definir("lazer", "200");
        Long idAlimentacao = orcamentos.buscarPorCategoria(1L, alimentacao.getId()).orElseThrow().getId();
        Long idLazer = orcamentos.buscarPorCategoria(1L, lazer.getId()).orElseThrow().getId();
        alertas.registrar(idAlimentacao, marco, NivelAlerta.ATENCAO);
        alertas.registrar(idLazer, marco, NivelAlerta.ATENCAO);

        definir("alimentação", "800"); // o mesmo valor: nada mudou
        assertThat(alertas.foiEnviado(idAlimentacao, marco, NivelAlerta.ATENCAO)).isTrue();

        definir("alimentação", "1000");
        assertThat(alertas.foiEnviado(idAlimentacao, marco, NivelAlerta.ATENCAO)).isFalse();
        assertThat(alertas.foiEnviado(idLazer, marco, NivelAlerta.ATENCAO)).isTrue();
    }

    @Test
    void cadaCategoriaTemOSeu() {
        definir("alimentação", "800");
        definir("lazer", "200");

        assertThat(orcamentos.todos()).hasSize(2);
        assertThat(orcamentos.buscarPorCategoria(1L, lazer.getId()).orElseThrow().getLimite())
                .isEqualTo(Dinheiro.de("200"));
    }

    @Test
    void categoriaDesconhecidaOuDeOutraPessoaMostraAsDisponiveis() {
        var esperado = new ResultadoOrcamento.CategoriaDesconhecida(List.of(alimentacao, lazer));

        assertThat(definir("viagens", "800")).isEqualTo(esperado);
        assertThat(definir(doOutro.getNome(), "800")).isEqualTo(esperado);
        assertThat(definir("alimento", "800")).isEqualTo(esperado); // o nome precisa ser inteiro
        assertThat(orcamentos.todos()).isEmpty();
    }
}
