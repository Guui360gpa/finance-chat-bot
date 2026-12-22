package br.com.guilherme.financebot.domain.valueobject;

import java.util.Objects;

/** Regra aprendida: descrição com esta palavra-chave vai para esta categoria (e o dono é o dela). */
public record RegraCategoria(String palavraChave, Categoria categoria) {

    public RegraCategoria {
        Objects.requireNonNull(palavraChave, "palavraChave não pode ser nula");
        Objects.requireNonNull(categoria, "categoria não pode ser nula");
    }
}
