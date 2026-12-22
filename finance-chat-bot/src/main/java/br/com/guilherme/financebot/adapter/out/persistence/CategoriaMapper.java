package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.domain.valueobject.Categoria;

import java.util.Objects;

/** Converte a entidade JPA para o modelo de domínio. */
public class CategoriaMapper {

    private CategoriaMapper() {
    }

    static Categoria paraDominio(CategoriaEntity e) {
        Objects.requireNonNull(e, "entidade não pode ser nula");
        return Categoria.reconstruir(e.getId(), e.getUsuarioId(), e.getNome());
    }
}
