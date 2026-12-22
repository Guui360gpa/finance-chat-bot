package br.com.guilherme.financebot.application.port.out;

import br.com.guilherme.financebot.domain.valueobject.Categoria;

import java.util.Optional;

/** Porta de saída: consulta as categorias de um usuário. */
public interface CategoriaRepository {

    /** Busca pelo nome exato, que é único por usuário. */
    Optional<Categoria> buscarPorNome(Long usuarioId, String nome);
}
