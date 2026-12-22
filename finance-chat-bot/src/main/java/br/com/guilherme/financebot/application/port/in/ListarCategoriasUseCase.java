package br.com.guilherme.financebot.application.port.in;

import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.util.List;

/** Porta de entrada: as categorias do usuário e o que o bot aprendeu sobre cada uma. */
public interface ListarCategoriasUseCase {

    /** Todas as categorias, na ordem em que foram criadas, inclusive as que não têm palavras. */
    List<CategoriaComPalavras> listar(Usuario usuario);
}
