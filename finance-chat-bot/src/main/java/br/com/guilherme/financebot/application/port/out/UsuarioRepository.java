package br.com.guilherme.financebot.application.port.out;

import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.util.List;
import java.util.Optional;

/** Porta de saída: guarda e consulta usuários. */
public interface UsuarioRepository {

    Optional<Usuario> buscarPorTelegramId(long telegramId);

    /** Todos os usuários, na ordem em que chegaram. */
    List<Usuario> listarTodos();

    /** Persiste o usuário e devolve a versão salva, já com id. */
    Usuario salvar(Usuario usuario);
}
