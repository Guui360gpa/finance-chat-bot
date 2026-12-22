package br.com.guilherme.financebot.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Detalhe do Spring Data: nada fora deste pacote deve depender dele. */
public interface CategoriaJpaRepository extends JpaRepository<CategoriaEntity, Long> {

    Optional<CategoriaEntity> findByUsuarioIdAndNome(Long usuarioId, String nome);

    Optional<CategoriaEntity> findByIdAndUsuarioId(Long id, Long usuarioId);

    List<CategoriaEntity> findByUsuarioIdOrderById(Long usuarioId);
}
