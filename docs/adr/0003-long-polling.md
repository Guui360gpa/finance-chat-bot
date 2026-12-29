# 0003. Receber mensagens por *long polling*, e não por webhook

- **Status:** aceito
- **Data:** 24/10/2026

## Contexto

O Telegram entrega mensagens de dois jeitos. No **webhook**, ele chama um endereço HTTPS público do bot. No **long polling**, o bot chama o `getUpdates`, e o Telegram segura a resposta até chegar uma mensagem ou o tempo acabar.

O projeto quer custo zero e que qualquer pessoa consiga rodar o próprio bot em casa.

## Decisão

Usar long polling, com espera de 30 segundos por chamada. O bot informa no `offset` até onde já leu, e o Telegram descarta o que ficou para trás. O `offset` fica só em memória.

## Alternativas

- **Webhook:** dispensa a conexão sempre aberta e permite hospedagens que dormem quando ninguém usa. Em troca, exige endereço público e certificado HTTPS.
- **Perguntar em intervalos fixos:** simples, mas ou demora a responder ou faz chamadas demais.

## Consequências

- Funciona atrás de qualquer roteador, sem domínio, certificado ou porta aberta.
- A resposta não espera o fim dos 30 segundos: o Telegram responde assim que chega uma mensagem.
- Só uma instância pode rodar por token. Uma segunda recebe o erro 409.
- O processo precisa ficar sempre ligado, o que pesa na escolha da hospedagem.
- O Telegram guarda as mensagens não lidas por até 24 horas. Se o bot ficar mais tempo desligado, elas se perdem.
- Ao reiniciar, o bot pode receber de novo o que já tratou. O [ADR 0006](0006-idempotencia.md) cuida disso.
