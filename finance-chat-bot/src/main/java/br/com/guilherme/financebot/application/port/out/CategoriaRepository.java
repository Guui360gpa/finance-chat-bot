package br.com.guilherme.financebot.application.port.out;

import br.com.guilherme.financebot.domain.valueobject.Categoria;

import java.util.List;
import java.util.Optional;

/** Porta de saída: guarda e consulta as categorias de um usuário. */
public interface CategoriaRepository {

    /** Busca pelo nome exato, que é único por usuário. */
    Optional<Categoria> buscarPorNome(Long usuarioId, String nome);

    /** Só encontra se a categoria for deste usuário. */
    Optional<Categoria> buscarPorId(Long usuarioId, Long categoriaId);

    /** Todas as categorias do usuário, na ordem em que foram criadas. */
    List<Categoria> listarPorUsuario(Long usuarioId);

    /** Persiste a categoria e devolve a versão salva, já com id. */
    Categoria salvar(Categoria categoria);
}
