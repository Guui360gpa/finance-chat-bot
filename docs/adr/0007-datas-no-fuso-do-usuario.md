# 0007. Guardar o instante e calcular o dia no fuso do usuário

- **Status:** aceito
- **Data:** 24/10/2026, ampliado em 29/12/2026 com a hora do envio

## Contexto

"Hoje" e "este mês" dependem de onde a pessoa está. Um gasto às 22h em São Paulo já é do dia seguinte em UTC, que é o fuso comum em servidores. Na virada do mês, ele cairia no orçamento errado.

## Decisão

- O banco guarda o **instante** (`TIMESTAMPTZ`), que é o mesmo no mundo inteiro.
- Cada usuário tem um fuso, `America/Sao_Paulo` por padrão. O dia e o mês são calculados com ele, na hora de usar.
- O dia do gasto vem da hora em que a mensagem foi **enviada**, e não lida. Um gasto enviado às 23h50 com o bot desligado continua sendo daquele dia.
- Períodos incluem o início e excluem o fim. Uma transação à meia-noite do dia 1 pertence a um mês só.
- A hora atual vem de um `Clock` recebido de fora. O `ArquiteturaTest` recusa `Instant.now()` e o fuso do servidor.

## Alternativas

- **Guardar a data local, sem fuso:** mais simples, mas a mesma hora significaria momentos diferentes para cada pessoa.
- **Usar o fuso do servidor:** funcionaria em casa e quebraria ao mudar de hospedagem.

## Consequências

- O bot dá a mesma resposta em qualquer servidor.
- Os testes viram o mês sem esperar, trocando o `Clock`.
- O relatório mensal roda a cada hora cheia, porque o dia 1 às 8h chega em momentos diferentes para cada fuso.
- Quando a hora exata não é conhecida, como em "ontem", o bot guarda meio-dia. A hora dessas transações não tem significado.
- Ainda não há comando para trocar o fuso.
