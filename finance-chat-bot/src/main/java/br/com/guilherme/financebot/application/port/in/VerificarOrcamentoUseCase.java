package br.com.guilherme.financebot.application.port.in;

import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

/** Porta de entrada: confere se uma transação levou o orçamento da categoria a um nível de alerta. */
public interface VerificarOrcamentoUseCase {

    void verificar(Usuario usuario, Transacao transacao);
}
