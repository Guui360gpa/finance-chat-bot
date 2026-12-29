# 0006. Não registrar nem avisar em dobro

- **Status:** aceito
- **Data:** 24/10/2026, ampliado em 29/12/2026 com o relatório mensal

## Contexto

O Telegram pode entregar a mesma mensagem mais de uma vez, por exemplo se o bot cair antes de confirmar a leitura. Sem cuidado, "gastei 45 no mercado" viraria dois gastos. O mesmo vale para os avisos: ninguém quer o alerta de 80% a cada compra.

Uma operação é **idempotente** quando repeti-la não muda o resultado.

## Decisão

Guardar no banco o que já foi feito. A **ordem** muda conforme o que é pior, repetir ou perder:

| O quê | Tabela | Ordem | Por quê |
|---|---|---|---|
| Mensagens e escolhas de categoria | `update_processado` | Marca e processa na mesma transação do banco | Gasto em dobro é dado errado |
| Alertas de orçamento | `alerta_enviado` | Envia e depois marca | Um aviso repetido é melhor do que nenhum |
| Relatório do mês | `relatorio_enviado` | Envia e depois marca | Idem |

A marca da mensagem usa `INSERT ... ON CONFLICT DO NOTHING`: o próprio banco diz se ela é nova. A checagem fica em classes como `ProcessarMensagemIdempotente`, que embrulham o caso de uso sem que ele saiba (padrão Decorator).

## Alternativas

- **Guardar só o último `offset`:** uma linha em vez de uma tabela. Mas o `offset` e o gasto teriam de ser gravados juntos, e o adapter do Telegram passaria a participar da transação do banco.
- **Marcar o aviso antes de enviar:** nunca repetiria, mas uma falha do Telegram faria o aviso sumir.

## Consequências

- Se o tratamento falhar no meio, o gasto e a marca são desfeitos juntos.
- Mesmo assim, o polling segue para a próxima mensagem, para que uma com problema não trave o bot. A que falhou fica só no log, e a pessoa precisa enviá-la de novo.
- Se o gasto foi gravado e o Telegram falhou na resposta, o gasto permanece e a pessoa fica sem a confirmação.
- Se o bot cair entre enviar um aviso e marcá-lo, o aviso sai repetido.
- A tabela `update_processado` só cresce, porque nada apaga as linhas antigas. No uso pessoal isso é pouco.
