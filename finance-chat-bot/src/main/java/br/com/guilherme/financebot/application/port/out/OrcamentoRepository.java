package br.com.guilherme.financebot.application.port.out;

import br.com.guilherme.financebot.domain.valueobject.Orcamento;

import java.util.List;
import java.util.Optional;

/** Porta de saída: guarda e consulta os orçamentos. Há no máximo um por categoria. */
public interface OrcamentoRepository {

    Optional<Orcamento> buscarPorCategoria(Long usuarioId, Long categoriaId);

    /** Todos os orçamentos do usuário, no máximo um por categoria. */
    List<Orcamento> listarPorUsuario(Long usuarioId);

    /** Persiste o orçamento (novo ou alterado) e devolve a versão salva, já com id. */
    Orcamento salvar(Orcamento orcamento);
}
