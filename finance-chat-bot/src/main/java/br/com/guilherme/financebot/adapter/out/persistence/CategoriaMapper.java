package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.domain.valueobject.Categoria;

import java.util.Objects;

/** Converte entre o modelo de domínio e a entidade JPA. */
public class CategoriaMapper {

    private CategoriaMapper() {
    }

    static CategoriaEntity paraEntidade(Categoria c) {
        Objects.requireNonNull(c, "categoria não pode ser nula");
        return new CategoriaEntity(c.getId(), c.getUsuarioId(), c.getNome());
    }

    static Categoria paraDominio(CategoriaEntity e) {
        Objects.requireNonNull(e, "entidade não pode ser nula");
        return Categoria.reconstruir(e.getId(), e.getUsuarioId(), e.getNome());
    }
}
