package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.CategoriaComPalavras;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Usuario;
import br.com.guilherme.financebot.testsupport.CategoriaRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.RegraCategoriaRepositoryEmMemoria;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ListarCategoriasServiceTest {

    private final Usuario usuario = Usuario.reconstituir(1L, 999L, "Guilherme",
            ZoneId.of("America/Sao_Paulo"), Instant.parse("2026-01-01T00:00:00Z"));
    private final CategoriaRepositoryEmMemoria categorias = new CategoriaRepositoryEmMemoria();
    private final RegraCategoriaRepositoryEmMemoria regras = new RegraCategoriaRepositoryEmMemoria();
    private final ListarCategoriasService servico = new ListarCategoriasService(categorias, regras);

    @Test
    void juntaCadaCategoriaComAsPalavrasDelaEmOrdemAlfabetica() {
        Categoria alimentacao = categorias.adicionar(1L, "Alimentação");
        Categoria lazer = categorias.adicionar(1L, "Lazer");
        regras.adicionar("padaria", alimentacao);
        regras.adicionar("acai", alimentacao);

        assertThat(servico.listar(usuario)).containsExactly(
                new CategoriaComPalavras(alimentacao, List.of("acai", "padaria")),
                new CategoriaComPalavras(lazer, List.of()));
    }

    @Test
    void naoMostraNadaDeOutraPessoa() {
        Categoria minha = categorias.adicionar(1L, "Lazer");
        regras.adicionar("padaria", categorias.adicionar(2L, "Alimentação"));

        assertThat(servico.listar(usuario)).containsExactly(new CategoriaComPalavras(minha, List.of()));
    }
}
