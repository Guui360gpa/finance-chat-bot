package br.com.guilherme.financebot.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Detalhe do Spring Data: nada fora deste pacote deve depender dele. */
public interface OrcamentoJpaRepository extends JpaRepository<OrcamentoEntity, Long> {

    Optional<OrcamentoEntity> findByUsuarioIdAndCategoriaId(Long usuarioId, Long categoriaId);

    List<OrcamentoEntity> findByUsuarioId(Long usuarioId);
}
