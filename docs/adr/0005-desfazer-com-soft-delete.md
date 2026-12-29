# 0005. O `/desfazer` marca a transação em vez de apagar

- **Status:** aceito
- **Data:** 24/10/2026

## Contexto

Errar um registro é comum, e o `/desfazer` precisa ser simples. Mas apagar a linha do banco também apaga a pista do que aconteceu, justamente quando alguém estranha um total.

## Decisão

Usar *soft delete*. O `/desfazer` preenche a coluna `desfeita_em` da última transação registrada que ainda vale. A linha continua no banco e deixa de contar nas somas. Repetir o comando desfaz a anterior.

"Última" é a última **registrada**, e não a de data mais recente: quem acabou de anotar um gasto de ontem quer desfazer esse.

## Alternativas

- **`DELETE`:** mais simples, e nenhuma soma precisaria se lembrar das desfeitas. Perde o histórico.
- **Tabela de histórico:** separa bem os dados, mas é mais uma tabela para um caso pequeno.

## Consequências

- Dá para saber o que foi desfeito e quando.
- Quem descarta as desfeitas é o `Extrato`, e todas as somas passam por ele. Uma soma nova feita por fora, por exemplo direto no SQL, daria um total errado sem erro nenhum na tela.
- O dado pessoal continua guardado. O `/desfazer` não serve para atender um pedido de exclusão pela LGPD, e o README avisa isso.
- Não há comando para refazer.
