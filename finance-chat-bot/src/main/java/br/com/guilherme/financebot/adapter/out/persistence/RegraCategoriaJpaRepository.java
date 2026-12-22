package br.com.guilherme.financebot.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/** Detalhe do Spring Data: nada fora deste pacote deve depender dele. */
public interface RegraCategoriaJpaRepository extends JpaRepository<RegraCategoriaEntity, Long> {

    /**
     * Traz as regras e as categorias numa consulta só (sem N+1). O join também exige que a
     * categoria seja do mesmo usuário, o que as FKs da tabela sozinhas não garantem.
     */
    @Query("""
            select new br.com.guilherme.financebot.adapter.out.persistence.RegraComCategoria(r.palavraChave, c)
            from RegraCategoriaEntity r
            join CategoriaEntity c on c.id = r.categoriaId and c.usuarioId = r.usuarioId
            where r.usuarioId = :usuarioId""")
    List<RegraComCategoria> buscarPorUsuario(@Param("usuarioId") Long usuarioId);
}
