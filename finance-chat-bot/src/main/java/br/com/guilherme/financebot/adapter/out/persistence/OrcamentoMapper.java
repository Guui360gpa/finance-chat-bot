package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;

import java.util.Objects;

/** Converte entre o modelo de domínio e a entidade JPA. */
public class OrcamentoMapper {

    private OrcamentoMapper() {
    }

    static OrcamentoEntity paraEntidade(Orcamento o) {
        Objects.requireNonNull(o, "orçamento não pode ser nulo");
        return new OrcamentoEntity(o.getId(), o.getUsuarioId(), o.getCategoriaId(), o.getLimite().valor());
    }

    static Orcamento paraDominio(OrcamentoEntity e) {
        Objects.requireNonNull(e, "entidade não pode ser nula");
        return Orcamento.reconstruir(e.getId(), e.getUsuarioId(), e.getCategoriaId(), Dinheiro.de(e.getLimite()));
    }
}
