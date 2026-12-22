package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.EscolhaDeCategoria;
import br.com.guilherme.financebot.application.port.in.EscolherCategoriaUseCase;
import br.com.guilherme.financebot.application.port.out.UpdateProcessadoRepository;

import java.util.Objects;

/** Decorator de idempotência, como o ProcessarMensagemIdempotente: um toque reentregue é ignorado. */
public class EscolherCategoriaIdempotente implements EscolherCategoriaUseCase {

    private static final System.Logger LOG = System.getLogger(EscolherCategoriaIdempotente.class.getName());

    private final UpdateProcessadoRepository updates;
    private final EscolherCategoriaUseCase delegado;

    public EscolherCategoriaIdempotente(UpdateProcessadoRepository updates, EscolherCategoriaUseCase delegado) {
        this.updates = Objects.requireNonNull(updates, "updates não pode ser nulo");
        this.delegado = Objects.requireNonNull(delegado, "delegado não pode ser nulo");
    }

    @Override
    public void escolher(EscolhaDeCategoria escolha) {
        Objects.requireNonNull(escolha, "escolha não pode ser nula");
        if (!updates.registrarSeNovo(escolha.updateId())) {
            LOG.log(System.Logger.Level.INFO, "Update " + escolha.updateId() + " já processado, ignorando.");
            return;
        }
        delegado.escolher(escolha);
    }
}
