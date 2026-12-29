# 0009. Verificar o orçamento por evento, depois do commit

- **Status:** aceito
- **Data:** 23/12/2026

## Contexto

Registrar um gasto pode estourar um orçamento, e trocar a categoria também. Se cada caso de uso chamasse a verificação, os dois precisariam conhecer orçamentos e alertas. Além disso, uma falha no alerta poderia desfazer o gasto.

## Decisão

Usar eventos (padrão Observer). O registro publica `TransacaoRegistradaEvent`, a troca publica `TransacaoCategorizadaEvent`, e nenhum dos dois sabe quem ouve. O `VerificarOrcamentoListener` ouve ambos.

O listener roda **depois do commit** (`AFTER_COMMIT`) e em uma transação própria (`REQUIRES_NEW`).

Os eventos são os do próprio Spring, dentro do mesmo processo. A aplicação só conhece a porta `PublicadorDeEventos`.

## Alternativas

- **Chamada direta:** mais fácil de seguir no código, mas acopla o registro ao orçamento.
- **Fila externa, como RabbitMQ ou Kafka:** o evento sobreviveria a uma queda. É mais um serviço para rodar, demais para um bot pessoal.

## Consequências

- Uma falha no alerta não apaga o gasto, e um gasto que não foi gravado não gera alerta.
- Uma reação nova a um gasto entra como outro listener, sem mexer no registro.
- Se o bot cair entre o commit e o alerta, aquele evento se perde. O próximo gasto da categoria no mês refaz a conta e avisa.
- **Limitação conhecida:** tirar um gasto de uma categoria não faz o orçamento dela esquecer o alerta já enviado. Se ela voltar a 80% no mesmo mês, o aviso não se repete. O `/desfazer` já trata esse caso.
