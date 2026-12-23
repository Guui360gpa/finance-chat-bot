package br.com.guilherme.financebot.application.port.in;

/**
 * O usuário tocou em "Trocar categoria". Ainda não disse qual é a certa: isso vem depois, como uma
 * EscolhaDeCategoria.
 *
 * O id da transação veio de fora, então quem trata precisa conferir se ela é mesmo de quem tocou.
 *
 * @param updateId   identificador único do update no canal (base da idempotência)
 * @param telegramId quem tocou no botão
 */
public record PedidoDeTroca(long updateId, long telegramId, long transacaoId) {
}
