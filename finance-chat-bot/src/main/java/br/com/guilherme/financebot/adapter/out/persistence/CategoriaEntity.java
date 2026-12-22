package br.com.guilherme.financebot.adapter.out.persistence;

import jakarta.persistence.*;
import lombok.Getter;

/** Representação da tabela "categoria" (migration V1). */
@Entity
@Table(name = "categoria")
@Getter
public class CategoriaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 50)
    private String nome;

    protected CategoriaEntity() {}

    public CategoriaEntity(Long id, Long usuarioId, String nome) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.nome = nome;
    }
}
