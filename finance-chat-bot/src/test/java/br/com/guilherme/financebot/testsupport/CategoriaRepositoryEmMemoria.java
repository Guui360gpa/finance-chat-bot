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
        return salvar(Categoria.nova(usuarioId, nome));
    }

    @Override
    public Categoria salvar(Categoria categoria) {
        Categoria salva = Categoria.reconstruir(categorias.size() + 1L, categoria.getUsuarioId(), categoria.getNome());
        categorias.add(salva);
        return salva;
    }

    @Override
    public List<Categoria> listarPorUsuario(Long usuarioId) {
        return categorias.stream().filter(c -> c.getUsuarioId().equals(usuarioId)).toList();
    }

    @Override
    public Optional<Categoria> buscarPorId(Long usuarioId, Long categoriaId) {
        return listarPorUsuario(usuarioId).stream().filter(c -> c.getId().equals(categoriaId)).findFirst();
    }

    @Override
    public Optional<Categoria> buscarPorNome(Long usuarioId, String nome) {
        return categorias.stream()
                .filter(c -> c.getUsuarioId().equals(usuarioId))
                .filter(c -> c.getNome().equals(nome))
                .findFirst();
    }
}
