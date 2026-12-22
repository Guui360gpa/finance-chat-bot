package br.com.guilherme.financebot.adapter.out.persistence;

import jakarta.persistence.*;
import lombok.Getter;

/**
 * Representação da tabela "regra_categoria" (migration V1). Como na TransacaoEntity, as
 * referências são colunas simples, não @ManyToOne.
 */
@Entity
@Table(name = "regra_categoria")
@Getter
public class RegraCategoriaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "palavra_chave", nullable = false, length = 60)
    private String palavraChave;

    @Column(name = "categoria_id", nullable = false)
    private Long categoriaId;

    protected RegraCategoriaEntity() {}

    public RegraCategoriaEntity(Long id, Long usuarioId, String palavraChave, Long categoriaId) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.palavraChave = palavraChave;
        this.categoriaId = categoriaId;
    }
}
