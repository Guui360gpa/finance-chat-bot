package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.PedidoDeTroca;
import br.com.guilherme.financebot.application.port.in.PedirTrocaDeCategoriaUseCase;
import br.com.guilherme.financebot.application.port.out.UpdateProcessadoRepository;

import java.util.Objects;

/** Decorator de idempotência, como o EscolherCategoriaIdempotente: um toque reentregue não repete a pergunta. */
public class PedirTrocaDeCategoriaIdempotente implements PedirTrocaDeCategoriaUseCase {

    private static final System.Logger LOG = System.getLogger(PedirTrocaDeCategoriaIdempotente.class.getName());

    private final UpdateProcessadoRepository updates;
    private final PedirTrocaDeCategoriaUseCase delegado;

    public PedirTrocaDeCategoriaIdempotente(UpdateProcessadoRepository updates, PedirTrocaDeCategoriaUseCase delegado) {
        this.updates = Objects.requireNonNull(updates, "updates não pode ser nulo");
        this.delegado = Objects.requireNonNull(delegado, "delegado não pode ser nulo");
    }

    @Override
    public void pedir(PedidoDeTroca pedido) {
        Objects.requireNonNull(pedido, "pedido não pode ser nulo");
        if (!updates.registrarSeNovo(pedido.updateId())) {
            LOG.log(System.Logger.Level.INFO, "Update " + pedido.updateId() + " já processado, ignorando.");
            return;
        }
        delegado.pedir(pedido);
    }
}
