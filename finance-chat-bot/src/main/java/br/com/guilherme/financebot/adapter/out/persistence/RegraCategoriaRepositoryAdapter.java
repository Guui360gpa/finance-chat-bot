package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.application.port.out.RegraCategoriaRepository;
import br.com.guilherme.financebot.domain.valueobject.RegraCategoria;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Adapter de saída: implementa a porta RegraCategoriaRepository. Lê com JPA e grava com SQL. */
@Repository
public class RegraCategoriaRepositoryAdapter implements RegraCategoriaRepository {

    /** Upsert: insere ou, se a palavra-chave já existir para o usuário, atualiza, num comando só. */
    private static final String INSERIR_OU_ATUALIZAR = """
            INSERT INTO regra_categoria (usuario_id, palavra_chave, categoria_id) VALUES (?, ?, ?)
            ON CONFLICT (usuario_id, palavra_chave) DO UPDATE SET categoria_id = EXCLUDED.categoria_id""";

    private final RegraCategoriaJpaRepository jpa;
    private final JdbcTemplate jdbc;

    public RegraCategoriaRepositoryAdapter(RegraCategoriaJpaRepository jpa, JdbcTemplate jdbc) {
        this.jpa = jpa;
        this.jdbc = jdbc;
    }

    @Override
    public List<RegraCategoria> listarPorUsuario(Long usuarioId) {
        return jpa.buscarPorUsuario(usuarioId).stream()
                .map(linha -> new RegraCategoria(linha.palavraChave(), CategoriaMapper.paraDominio(linha.categoria())))
                .toList();
    }

    @Override
    public void salvar(RegraCategoria regra) {
        jdbc.update(INSERIR_OU_ATUALIZAR,
                regra.categoria().getUsuarioId(), regra.palavraChave(), regra.categoria().getId());
    }
}
