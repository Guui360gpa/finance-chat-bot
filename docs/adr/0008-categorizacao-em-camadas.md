# 0008. Categorizar em camadas e aprender com as correções

- **Status:** aceito
- **Data:** 24/10/2026

## Contexto

Escolher a categoria a cada gasto dá trabalho, e o projeto existe para tirar esse trabalho. Mas nenhuma lista pronta acerta tudo: "padaria do zé" pode ser Alimentação para uma pessoa e Lazer para outra.

## Decisão

Tentar uma camada de cada vez, e a primeira que souber responde:

1. as regras que o próprio usuário ensinou;
2. um dicionário padrão, com palavras como mercado, uber e farmácia;
3. se nenhuma souber, o gasto é gravado sem categoria, e o bot pergunta com botões.

O toque no botão vira uma regra em `regra_categoria`, que vale só para aquele usuário. Cada camada é uma `CategorizadorStrategy` (padrão Strategy), e o `CategorizadorEmCamadas` as junta como se fossem uma só (padrão Composite).

A comparação usa palavras inteiras, sem acentos nem maiúsculas, e a expressão mais longa ganha: "uber eats" vem antes de "uber".

## Alternativas

- **Inteligência artificial (LLM):** entenderia frases mais livres, mas tem custo por uso e envia dados financeiros a terceiros. Pode entrar no futuro como mais uma camada.
- **Sempre perguntar:** nunca erra, mas cansa.

## Consequências

- A correção vale na mensagem seguinte, sem treinamento, e dá para explicar cada escolha.
- O gasto nunca espera a categoria: ele é gravado antes da pergunta.
- Uma correção não muda os gastos antigos, só os próximos.
- O dicionário precisa ser mantido à mão.
