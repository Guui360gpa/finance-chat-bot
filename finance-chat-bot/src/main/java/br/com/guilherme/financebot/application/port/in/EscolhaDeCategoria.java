package br.com.guilherme.financebot.application.port.in;

/**
 * O usuário tocou no botão de uma categoria. Já vem sem detalhes do Telegram.
 *
 * Os ids da transação e da categoria vieram de fora, então são só um PEDIDO: quem trata precisa
 * conferir se os dois são mesmo de quem tocou.
 *
 * @param updateId   identificador único do update no canal (base da idempotência)
 * @param telegramId quem tocou no botão
 */
public record EscolhaDeCategoria(long updateId, long telegramId, long transacaoId, long categoriaId) {
}
