package br.com.guilherme.financebot.application.port.in;

import br.com.guilherme.financebot.domain.valueobject.Categoria;

/** O que pode acontecer ao criar uma categoria. É selada pelo mesmo motivo do ResultadoOrcamento. */
public sealed interface ResultadoNovaCategoria {

    record Criada(Categoria categoria) implements ResultadoNovaCategoria {
    }

    /** @param existente a que o usuário já tem, que pode diferir nas maiúsculas e nos acentos */
    record JaExiste(Categoria existente) implements ResultadoNovaCategoria {
    }

    /** Também vale para um nome sem nenhuma letra ou número, como um emoji sozinho. */
    record NomeVazio() implements ResultadoNovaCategoria {
    }

    record NomeLongoDemais(int maximo) implements ResultadoNovaCategoria {
    }
}
