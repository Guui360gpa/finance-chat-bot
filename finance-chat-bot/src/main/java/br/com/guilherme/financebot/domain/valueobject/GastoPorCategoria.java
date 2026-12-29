package br.com.guilherme.financebot.domain.valueobject;

import java.util.Objects;
import java.util.Optional;

/**
 * Uma linha do resumo: quanto saiu numa categoria e como isso se compara com o orçamento dela.
 *
 * @param categoria vazia para os gastos "Sem categoria"
 * @param consumo   vazio se a categoria não tem orçamento
 */
public record GastoPorCategoria(Optional<Categoria> categoria, Dinheiro gasto, Optional<ConsumoOrcamento> consumo) {

    public GastoPorCategoria {
        Objects.requireNonNull(categoria, "categoria não pode ser nula");
        Objects.requireNonNull(gasto, "gasto não pode ser nulo");
        Objects.requireNonNull(consumo, "consumo não pode ser nulo");
    }
}
