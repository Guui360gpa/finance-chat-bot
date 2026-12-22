package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.domain.valueobject.Categoria;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CategoriaMapperTest {

    @Test
    void categoriaNovaViraEntidadeSemId() {
        CategoriaEntity entidade = CategoriaMapper.paraEntidade(Categoria.nova(1L, "Alimentação"));

        assertThat(entidade.getId()).isNull();
        assertThat(entidade.getUsuarioId()).isEqualTo(1L);
        assertThat(entidade.getNome()).isEqualTo("Alimentação");
    }

    @Test
    void entidadeViraCategoriaDoDominio() {
        Categoria categoria = CategoriaMapper.paraDominio(new CategoriaEntity(10L, 1L, "Alimentação"));

        assertThat(categoria.getId()).isEqualTo(10L);
        assertThat(categoria.getUsuarioId()).isEqualTo(1L);
        assertThat(categoria.getNome()).isEqualTo("Alimentação");
    }
}
