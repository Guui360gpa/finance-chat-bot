package br.com.guilherme.financebot.application.port.out;

import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.util.List;

/**
 * Porta de saída: enviar uma mensagem ao usuário. A aplicação não sabe qual é o canal;
 * hoje o adapter é o TelegramNotificador, amanhã pode ser WhatsApp.
 */

public interface NotificadorPort {

    void notificar(Usuario destinatario, String mensagem);

    /**
     * Envia a mensagem com uma opção para cada categoria. A escolha chega depois, como um novo
     * evento de entrada: este método não espera a resposta.
     *
     * @param opcoes pelo menos uma categoria, na ordem em que devem aparecer
     */
    void perguntarCategoria(Usuario destinatario, String mensagem, Long transacaoId, List<Categoria> opcoes);

    /**
     * Envia a mensagem com a opção de trocar a categoria da transação. Se o usuário a usar, o
     * pedido chega depois, como um novo evento de entrada.
     */
    void oferecerTrocaDeCategoria(Usuario destinatario, String mensagem, Long transacaoId);
}
