package br.com.guilherme.financebot.application.port.in;

/** Porta de entrada: o que o canal (Telegram) chama quando o usuário quer trocar a categoria de uma transação. */
public interface PedirTrocaDeCategoriaUseCase {

    void pedir(PedidoDeTroca pedido);
}
