package br.com.guilherme.financebot.application.port.in;

import br.com.guilherme.financebot.domain.valueobject.Usuario;

/** Porta de entrada: desfaz a última transação que o usuário registrou e responde o que foi desfeito. */
public interface DesfazerUltimaTransacaoUseCase {

    void desfazer(Usuario usuario);
}
