package br.com.guilherme.financebot.domain.valueobject;

import lombok.Getter;

import java.util.Objects;

@Getter
public final class Categoria {

    /** Tamanho da coluna categoria.nome. */
    public static final int NOME_MAX = 50;

    private final Long id;
    private final Long usuarioId;
   private final String nome;

    public Categoria(Long id, Long usuarioId, String nome) {
        this.id = id;
        this.usuarioId = Objects.requireNonNull(usuarioId,"usuarioId não pode ser nulo");
        this.nome = validarNome(nome);
    }

    public static Categoria nova(Long usuarioId, String nome) {
        return new Categoria(null,usuarioId,nome);
    }

    public static Categoria reconstruir(Long id,Long usuarioId, String nome) {
        return new Categoria(Objects.requireNonNull(id,"id não pode ser nulo"),usuarioId,nome);
    }

    private String validarNome(String nome) {

        Objects.requireNonNull(nome,"nome não pode ser nulo");
        String limpo = nome.strip();

        if (limpo.isEmpty()) {
            throw new IllegalArgumentException("nome da categoria não pode ser vazio");
        }
        if (limpo.length() > NOME_MAX) {
            throw new IllegalArgumentException("nome da categoria excede " + NOME_MAX + " de caracteres");
        }
        return limpo;
    }
}
