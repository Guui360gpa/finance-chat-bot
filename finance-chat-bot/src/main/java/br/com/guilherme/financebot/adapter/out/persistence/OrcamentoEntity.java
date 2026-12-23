package br.com.guilherme.financebot.adapter.out.persistence;

import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;

/** Representação da tabela "orcamento" (migration V1). As referências são colunas simples, não @ManyToOne. */
@Entity
@Table(name = "orcamento")
@Getter
public class OrcamentoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "categoria_id", nullable = false)
    private Long categoriaId;

    @Column(name = "limite", nullable = false, precision = 12, scale = 2)
    private BigDecimal limite;

    protected OrcamentoEntity() {}

    public OrcamentoEntity(Long id, Long usuarioId, Long categoriaId, BigDecimal limite) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.categoriaId = categoriaId;
        this.limite = limite;
    }
}
