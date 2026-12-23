package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.ResultadoNovaCategoria;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Usuario;
import br.com.guilherme.financebot.testsupport.CategoriaRepositoryEmMemoria;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class CriarCategoriaServiceTest {

    private final Usuario usuario = Usuario.reconstituir(1L, 999L, "Guilherme",
            ZoneId.of("America/Sao_Paulo"), Instant.parse("2026-01-01T00:00:00Z"));
    private final CategoriaRepositoryEmMemoria categorias = new CategoriaRepositoryEmMemoria();
    private final CriarCategoriaService servico = new CriarCategoriaService(categorias);

    private final Categoria saude = categorias.adicionar(1L, "Saúde");

    private int quantas() {
        return categorias.listarPorUsuario(1L).size();
    }

    @Test
    void criaParaOUsuarioComONomeComoFoiEscrito() {
        assertThat(servico.criar(usuario, "  Pets  e\nplantas ")).isInstanceOf(ResultadoNovaCategoria.Criada.class);

        assertThat(categorias.listarPorUsuario(1L).getLast().getNome()).isEqualTo("Pets e plantas");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Saúde", "saude", "SAÚDE"})
    void nomeRepetidoNaoCriaOutra(String nome) {
        assertThat(servico.criar(usuario, nome)).isEqualTo(new ResultadoNovaCategoria.JaExiste(saude));
        assertThat(quantas()).isEqualTo(1);
    }

    @Test
    void aCategoriaDeOutraPessoaNaoContaComoRepetida() {
        categorias.adicionar(2L, "Pets");

        assertThat(servico.criar(usuario, "Pets")).isInstanceOf(ResultadoNovaCategoria.Criada.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "!!!", "\uD83D\uDC36"}) // o último é um emoji de cachorro
    void nomeSemLetraNemNumeroEhRecusado(String nome) {
        assertThat(servico.criar(usuario, nome)).isEqualTo(new ResultadoNovaCategoria.NomeVazio());
        assertThat(quantas()).isEqualTo(1);
    }

    @Test
    void aceitaAte50Caracteres() {
        assertThat(servico.criar(usuario, "x".repeat(51))).isEqualTo(new ResultadoNovaCategoria.NomeLongoDemais(50));
        assertThat(servico.criar(usuario, "x".repeat(50))).isInstanceOf(ResultadoNovaCategoria.Criada.class);
    }
}
