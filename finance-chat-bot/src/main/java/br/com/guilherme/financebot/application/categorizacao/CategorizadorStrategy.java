package br.com.guilherme.financebot.application.categorizacao;

import br.com.guilherme.financebot.domain.valueobject.Categoria;

import java.util.Optional;

/**
 * Strategy: um jeito de descobrir a categoria de uma transação a partir da descrição.
 * Devolve vazio quando não sabe, e quem chama decide o que fazer (tentar outra estratégia ou
 * deixar "Sem categoria").
 */
public interface CategorizadorStrategy {

    /**
     * @param usuarioId dono da transação; a categoria devolvida é sempre dele
     * @param descricao texto extraído pelo parser ("mercado", "padaria do zé"); pode ser nula
     */
    Optional<Categoria> categorizar(Long usuarioId, String descricao);
}
