# Decisões de arquitetura (ADRs)

Um ADR (*Architecture Decision Record*) é um texto curto que conta uma decisão: qual era o problema, o que foi escolhido, o que ficou de fora e o preço da escolha. O código mostra **como** o bot funciona. Os ADRs contam **por que** ele é assim.

| Nº | Decisão |
|---|---|
| [0001](0001-arquitetura-hexagonal.md) | Arquitetura hexagonal, com o centro em Java puro |
| [0002](0002-dinheiro-em-bigdecimal.md) | Dinheiro em `BigDecimal`, nunca em `double` |
| [0003](0003-long-polling.md) | Receber mensagens por *long polling*, e não por webhook |
| [0004](0004-restclient-direto.md) | Falar com o Telegram por HTTP direto, sem biblioteca |
| [0005](0005-desfazer-com-soft-delete.md) | O `/desfazer` marca a transação em vez de apagar |
| [0006](0006-idempotencia.md) | Não registrar nem avisar em dobro |
| [0007](0007-datas-no-fuso-do-usuario.md) | Guardar o instante e calcular o dia no fuso do usuário |
| [0008](0008-categorizacao-em-camadas.md) | Categorizar em camadas e aprender com as correções |
| [0009](0009-alertas-por-evento.md) | Verificar o orçamento por evento, depois do commit |
| [0010](0010-testes-com-postgresql-real.md) | Testar o banco com um PostgreSQL de verdade |

## Quando escrever um

Quando a escolha for difícil de desfazer, ou quando alguém puder perguntar "por que não fizeram do outro jeito?". Use o próximo número e as mesmas seções dos outros.

Um ADR aceito não é reescrito quando a decisão muda. Escreva um novo e marque o antigo como "Substituído pelo ADR 00XX". Assim o histórico do raciocínio não se perde.
