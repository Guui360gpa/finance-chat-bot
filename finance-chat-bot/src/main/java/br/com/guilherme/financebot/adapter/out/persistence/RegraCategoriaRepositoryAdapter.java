package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.application.port.out.RegraCategoriaRepository;
import br.com.guilherme.financebot.domain.valueobject.RegraCategoria;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Adapter de saída: implementa a porta RegraCategoriaRepository usando JPA. */
@Repository
public class RegraCategoriaRepositoryAdapter implements RegraCategoriaRepository {

    private final RegraCategoriaJpaRepository jpa;

    public RegraCategoriaRepositoryAdapter(RegraCategoriaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<RegraCategoria> listarPorUsuario(Long usuarioId) {
        return jpa.buscarPorUsuario(usuarioId).stream()
                .map(linha -> new RegraCategoria(linha.palavraChave(), CategoriaMapper.paraDominio(linha.categoria())))
                .toList();
    }
}
