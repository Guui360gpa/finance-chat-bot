# 0002. Dinheiro em `BigDecimal`, nunca em `double`

- **Status:** aceito
- **Data:** 24/10/2026

## Contexto

O `double` guarda números em base 2, e valores comuns como 0,10 não têm representação exata nela. Em Java, `0.1 + 0.2` dá `0.30000000000000004`. Num bot que soma gastos, o erro se acumula e o total deixa de bater.

## Decisão

Todo valor passa pela classe `Dinheiro` (padrão Value Object), que usa `BigDecimal` com duas casas e arredonda com `HALF_UP`. No banco, a coluna é `NUMERIC(12,2)`, que também é exata.

O `ArquiteturaTest` falha se aparecer `double` ou `float` no código do bot.

## Alternativas

- **`double`:** simples, mas inexato.
- **`long` em centavos:** exato e rápido. Exigiria converter na entrada e na saída, e é fácil esquecer se um número está em reais ou em centavos.

## Consequências

- As somas são exatas, e a leitura de `1.200,50` e a escrita de `R$ 1.200,50` ficam num lugar só.
- `BigDecimal` tem uma armadilha: `equals` diz que `2.0` e `2.00` são diferentes. Como `Dinheiro` fixa as duas casas, isso não acontece com ele.
- O maior valor de uma transação é R$ 9.999.999.999,99, o limite da coluna.
- Só há reais. Outra moeda exigiria mudar a classe e o banco.
