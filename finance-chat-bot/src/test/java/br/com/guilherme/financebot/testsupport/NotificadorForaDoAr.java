package br.com.guilherme.financebot.testsupport;

import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.util.List;

/** Fake de NotificadorPort que sempre falha, com a exceção escolhida pelo teste. */
public class NotificadorForaDoAr implements NotificadorPort {

    private final RuntimeException falha;

    public NotificadorForaDoAr(RuntimeException falha) {
        this.falha = falha;
    }

    @Override
    public void notificar(Usuario destinatario, String mensagem) {
        throw falha;
    }

    @Override
    public void perguntarCategoria(Usuario destinatario, String mensagem, Long transacaoId, List<Categoria> opcoes) {
        throw falha;
    }

    @Override
    public void oferecerTrocaDeCategoria(Usuario destinatario, String mensagem, Long transacaoId) {
        throw falha;
    }
}
