package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.application.port.out.CategoriaRepository;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Adapter de saída: implementa a porta CategoriaRepository usando JPA. */
@Repository
public class CategoriaRepositoryAdapter implements CategoriaRepository {

    private final CategoriaJpaRepository jpa;

    public CategoriaRepositoryAdapter(CategoriaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Categoria> buscarPorNome(Long usuarioId, String nome) {
        return jpa.findByUsuarioIdAndNome(usuarioId, nome).map(CategoriaMapper::paraDominio);
    }

    @Override
    public Optional<Categoria> buscarPorId(Long usuarioId, Long categoriaId) {
        return jpa.findByIdAndUsuarioId(categoriaId, usuarioId).map(CategoriaMapper::paraDominio);
    }

    @Override
    public List<Categoria> listarPorUsuario(Long usuarioId) {
        return jpa.findByUsuarioIdOrderById(usuarioId).stream().map(CategoriaMapper::paraDominio).toList();
    }

    @Override
    public Categoria salvar(Categoria categoria) {
        return CategoriaMapper.paraDominio(jpa.save(CategoriaMapper.paraEntidade(categoria)));
    }
}
