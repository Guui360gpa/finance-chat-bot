package br.com.guilherme.financebot.adapter.in.evento;

import br.com.guilherme.financebot.application.port.in.VerificarOrcamentoUseCase;
import br.com.guilherme.financebot.domain.event.EventoDeTransacao;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Objects;

/**
 * O "observador" do padrão Observer: ouve os eventos de transação e manda verificar o orçamento.
 *
 * - AFTER_COMMIT: só roda depois que o gasto está gravado de vez. Se o registro for desfeito, não há
 *   alerta. E uma falha aqui vira log do Spring, sem apagar o gasto.
 * - REQUIRES_NEW: a transação do registro já terminou, então esta verificação precisa da própria.
 */
@Component
public class VerificarOrcamentoListener {

    private final VerificarOrcamentoUseCase verificarOrcamento;

    public VerificarOrcamentoListener(VerificarOrcamentoUseCase verificarOrcamento) {
        this.verificarOrcamento = Objects.requireNonNull(verificarOrcamento, "verificarOrcamento não pode ser nulo");
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void aoMudarTransacao(EventoDeTransacao evento) {
        verificarOrcamento.verificar(evento.usuario(), evento.transacao());
    }
}
