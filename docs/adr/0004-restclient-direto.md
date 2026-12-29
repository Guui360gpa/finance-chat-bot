# 0004. Falar com o Telegram por HTTP direto, sem biblioteca

- **Status:** aceito
- **Data:** 29/10/2026

## Contexto

A API de bots do Telegram é HTTP com JSON. Existe a biblioteca TelegramBots para Java, que esconde esses detalhes. O projeto também serve para aprender, e o protocolo é uma das partes novas.

## Decisão

Chamar a API com o `RestClient` do Spring, sem biblioteca. O bot usa só três métodos: `getUpdates`, `sendMessage` e `answerCallbackQuery`.

## Alternativas

- **TelegramBots:** mais rápida para começar, com os tipos e as chamadas prontos. Esconderia o long polling e o `offset`, e seria mais uma dependência para manter atualizada.

## Consequências

- Não há dependência extra, e o protocolo fica visível no código.
- Cada recurso novo do Telegram, como enviar um PDF, precisa ser escrito à mão.
- Há dois clientes com tempos de espera diferentes: o do polling aguarda até 40 segundos, e o de envio, 10. Com o mesmo limite curto, o polling cairia antes da resposta.
- O token faz parte da URL, e as mensagens de erro do cliente HTTP costumam trazer a URL. Por isso, o token é trocado por `***` antes de qualquer log.
