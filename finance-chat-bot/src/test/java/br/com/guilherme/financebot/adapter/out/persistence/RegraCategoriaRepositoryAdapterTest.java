package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.RegraCategoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class RegraCategoriaRepositoryAdapterTest extends RepositorioTestBase {

    @Autowired
    private RegraCategoriaRepositoryAdapter regras;

    private Long guilherme;
    private Long joao;
    private Categoria lazer;

    @BeforeEach
    void criarUsuariosECategoria() {
        guilherme = novoUsuario(1);
        joao = novoUsuario(2);
        lazer = novaCategoria(guilherme, "Lazer");
    }

    @Test
    void devolveARegraComACategoriaDela() {
        regras.salvar(new RegraCategoria("cinema", lazer));
        irAoBanco();

        assertThat(regras.listarPorUsuario(guilherme)).singleElement()
                .usingRecursiveComparison().isEqualTo(new RegraCategoria("cinema", lazer));
    }

    @Test
    void ensinarDeNovoAMesmaPalavraTrocaACategoria() {
        Categoria outros = novaCategoria(guilherme, "Outros");
        regras.salvar(new RegraCategoria("cinema", lazer));
        regras.salvar(new RegraCategoria("cinema", outros));
        irAoBanco();

        assertThat(regras.listarPorUsuario(guilherme))
                .extracting(RegraCategoria::palavraChave, regra -> regra.categoria().getNome())
                .containsExactly(tuple("cinema", "Outros"));
    }

    @Test
    void cadaUsuarioTemAsSuasRegras() {
        Categoria outrosDoJoao = novaCategoria(joao, "Outros");
        regras.salvar(new RegraCategoria("cinema", lazer));
        regras.salvar(new RegraCategoria("cinema", outrosDoJoao));
        irAoBanco();

        assertThat(regras.listarPorUsuario(guilherme))
                .extracting(regra -> regra.categoria().getNome()).containsExactly("Lazer");
        assertThat(regras.listarPorUsuario(joao))
                .extracting(regra -> regra.categoria().getNome()).containsExactly("Outros");
    }

    /** As chaves estrangeiras aceitam esta linha, mas o join da consulta não a deixa passar. */
    @Test
    void ignoraARegraQueApontaParaACategoriaDeOutroUsuario() {
        jdbc.update("INSERT INTO regra_categoria (usuario_id, palavra_chave, categoria_id) VALUES (?, ?, ?)",
                joao, "cinema", lazer.getId());

        assertThat(regras.listarPorUsuario(joao)).isEmpty();
    }
}
