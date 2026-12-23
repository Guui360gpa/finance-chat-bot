package br.com.guilherme.financebot.application.port.in;

import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;

import java.util.List;
import java.util.Optional;

/**
 * O que pode acontecer ao definir um orçamento. É selada, como a MensagemInterpretada: quem trata
 * o resultado com um switch é obrigado pelo compilador a cobrir todos os casos.
 *
 * Categoria desconhecida é um resultado, e não uma exceção, porque errar o nome é parte do uso normal.
 */
public sealed interface ResultadoOrcamento {

    /** @param limiteAnterior vazio se a categoria ainda não tinha orçamento */
    record Definido(Categoria categoria, Dinheiro limite, Optional<Dinheiro> limiteAnterior) implements ResultadoOrcamento {
    }

    /** @param disponiveis as categorias que o usuário tem, para ele poder escolher uma */
    record CategoriaDesconhecida(List<Categoria> disponiveis) implements ResultadoOrcamento {

        public CategoriaDesconhecida {
            disponiveis = List.copyOf(disponiveis);
        }
    }
}
