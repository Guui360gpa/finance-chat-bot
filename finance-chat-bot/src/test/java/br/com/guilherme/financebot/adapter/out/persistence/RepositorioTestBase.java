package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Usuario;
import br.com.guilherme.financebot.testsupport.PostgresDeTeste;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;

/**
 * Base dos testes de repositório: os adapters de verdade, contra um PostgreSQL de verdade.
 *
 * O @DataJpaTest sobe só a parte de banco do Spring e desfaz cada teste com um rollback, então um não vê
 * os dados do outro. Todas as classes filhas dividem o mesmo contexto e, por isso, o mesmo contêiner.
 */
@DataJpaTest
@Import({
        PostgresDeTeste.class,
        AlertaEnviadoRepositoryAdapter.class,
        CategoriaRepositoryAdapter.class,
        OrcamentoRepositoryAdapter.class,
        RegraCategoriaRepositoryAdapter.class,
        RelatorioEnviadoRepositoryAdapter.class,
        TransacaoRepositoryAdapter.class,
        UpdateProcessadoRepositoryAdapter.class,
        UsuarioRepositoryAdapter.class
})
abstract class RepositorioTestBase {

    static final Instant AGORA = Instant.parse("2026-03-10T15:00:00Z");

    @Autowired
    UsuarioRepositoryAdapter usuarios;

    @Autowired
    CategoriaRepositoryAdapter categorias;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    private TestEntityManager entityManager;

    /**
     * Manda ao banco o que está pendente e esvazia a memória do JPA. Sem isto, a busca depois de um salvar
     * pode devolver o objeto que ainda está na memória, e o teste passaria sem ler o que foi gravado.
     */
    void irAoBanco() {
        entityManager.flush();
        entityManager.clear();
    }

    Long novoUsuario(long telegramId) {
        return usuarios.salvar(Usuario.novo(telegramId, "Usuário " + telegramId, AGORA)).getId();
    }

    Categoria novaCategoria(Long usuarioId, String nome) {
        return categorias.salvar(Categoria.nova(usuarioId, nome));
    }

    int contar(String tabela) {
        return jdbc.queryForObject("SELECT count(*) FROM " + tabela, Integer.class);
    }
}
