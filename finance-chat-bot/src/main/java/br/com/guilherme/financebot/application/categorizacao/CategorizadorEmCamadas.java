package br.com.guilherme.financebot.application.categorizacao;

import br.com.guilherme.financebot.domain.valueobject.Categoria;

import java.util.List;
import java.util.Optional;

/**
 * Tenta cada estratégia na ordem recebida, e a primeira que souber a resposta ganha. Se nenhuma
 * souber, devolve vazio: a transação fica "Sem categoria" (categoriaId nulo).
 *
 * Também é uma CategorizadorStrategy (padrão Composite): quem usa não sabe se está falando com
 * uma estratégia só ou com várias. A ordem das camadas é definida no config.
 */
public class CategorizadorEmCamadas implements CategorizadorStrategy {

    private final List<CategorizadorStrategy> camadas;

    public CategorizadorEmCamadas(List<CategorizadorStrategy> camadas) {
        this.camadas = List.copyOf(camadas);
    }

    @Override
    public Optional<Categoria> categorizar(Long usuarioId, String descricao) {
        for (CategorizadorStrategy camada : camadas) {
            Optional<Categoria> categoria = camada.categorizar(usuarioId, descricao);
            if (categoria.isPresent()) {
                return categoria;
            }
        }
        return Optional.empty();
    }
}
