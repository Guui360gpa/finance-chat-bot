package br.com.guilherme.financebot.application.port.in;

import br.com.guilherme.financebot.domain.valueobject.Usuario;

/** Porta de entrada: cria uma categoria do próprio usuário, além das que todos ganham no começo. */
public interface CriarCategoriaUseCase {

    /** @param nome como o usuário escreveu; pode vir vazio ou longo demais, e isso vira um resultado */
    ResultadoNovaCategoria criar(Usuario usuario, String nome);
}
