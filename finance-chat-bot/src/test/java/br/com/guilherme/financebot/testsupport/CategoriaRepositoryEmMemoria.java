package br.com.guilherme.financebot.testsupport;

import br.com.guilherme.financebot.application.port.out.CategoriaRepository;
import br.com.guilherme.financebot.domain.valueobject.Categoria;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Fake de CategoriaRepository: guarda em memória e atribui ids como o banco faria. */
public class CategoriaRepositoryEmMemoria implements CategoriaRepository {

    private final List<Categoria> categorias = new ArrayList<>();

    /** Prepara o cenário do teste. */
    public Categoria adicionar(Long usuarioId, String nome) {
        Categoria categoria = Categoria.reconstruir(categorias.size() + 1L, usuarioId, nome);
        categorias.add(categoria);
        return categoria;
    }

    @Override
    public Optional<Categoria> buscarPorNome(Long usuarioId, String nome) {
        return categorias.stream()
                .filter(c -> c.getUsuarioId().equals(usuarioId))
                .filter(c -> c.getNome().equals(nome))
                .findFirst();
    }
}
