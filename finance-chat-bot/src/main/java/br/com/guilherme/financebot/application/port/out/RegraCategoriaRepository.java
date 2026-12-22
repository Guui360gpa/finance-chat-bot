package br.com.guilherme.financebot.application.port.out;

import br.com.guilherme.financebot.domain.valueobject.RegraCategoria;

import java.util.List;

/** Porta de saída: consulta as regras aprendidas com as correções do usuário. */
public interface RegraCategoriaRepository {

    /** Todas as regras do usuário, sem ordem garantida. */
    List<RegraCategoria> listarPorUsuario(Long usuarioId);
}
