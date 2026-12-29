package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.domain.valueobject.Categoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CategoriaRepositoryAdapterTest extends RepositorioTestBase {

    private Long guilherme;
    private Long joao;

    @BeforeEach
    void criarUsuarios() {
        guilherme = novoUsuario(1);
        joao = novoUsuario(2);
    }

    @Test
    void encontraPeloNomeExato() {
        Categoria salva = novaCategoria(guilherme, "Alimentação");
        irAoBanco();

        assertThat(categorias.buscarPorNome(guilherme, "Alimentação")).get()
                .usingRecursiveComparison().isEqualTo(salva);
        assertThat(categorias.buscarPorNome(guilherme, "alimentação")).isEmpty();
    }

    @Test
    void umUsuarioNaoEncontraACategoriaDoOutro() {
        Categoria doJoao = novaCategoria(joao, "Lazer");
        irAoBanco();

        assertThat(categorias.buscarPorNome(guilherme, "Lazer")).isEmpty();
        assertThat(categorias.buscarPorId(guilherme, doJoao.getId())).isEmpty();
        assertThat(categorias.buscarPorId(joao, doJoao.getId())).isPresent();
    }

    @Test
    void listaSoAsDoUsuarioNaOrdemDeCriacao() {
        novaCategoria(guilherme, "Transporte");
        novaCategoria(joao, "Moradia");
        novaCategoria(guilherme, "Alimentação");
        irAoBanco();

        assertThat(categorias.listarPorUsuario(guilherme))
                .extracting(Categoria::getNome).containsExactly("Transporte", "Alimentação");
    }

    @Test
    void doisUsuariosPodemTerOMesmoNome() {
        novaCategoria(guilherme, "Lazer");
        novaCategoria(joao, "Lazer");

        assertThat(contar("categoria")).isEqualTo(2);
    }

    @Test
    void oBancoRecusaONomeRepetidoNoMesmoUsuario() {
        novaCategoria(guilherme, "Lazer");

        assertThatThrownBy(() -> novaCategoria(guilherme, "Lazer"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
