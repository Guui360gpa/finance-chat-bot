# 0010. Testar o banco com um PostgreSQL de verdade

- **Status:** aceito
- **Data:** 24/10/2026, aplicado em 29/12/2026

## Contexto

Os repositórios usam recursos do PostgreSQL, como `ON CONFLICT` e `TIMESTAMPTZ`, e as tabelas nascem das migrations do Flyway. Um teste contra outro banco pode passar e o bot falhar.

## Decisão

Usar o Testcontainers. Os testes que precisam de banco sobem um PostgreSQL 17 temporário no Docker, a mesma versão do `docker-compose.yml`, e aplicam as migrations reais.

A configuração de teste aponta para um banco que não existe. Quem esquecer de pedir o contêiner vê o teste falhar, em vez de gravar no banco do bot.

As regras de negócio continuam em testes sem banco, que são a maioria.

## Alternativas

- **H2 em memória:** mais rápido e sem Docker, mas não é o PostgreSQL.
- **O banco do `docker-compose`:** já está pronto, mas mistura os testes com os dados de verdade.

## Consequências

- Uma migration com erro aparece no teste, e não no banco do usuário.
- Rodar todos os testes exige o Docker ligado.
- O build da imagem do bot pula os testes, porque não há Docker dentro dele. Quem os roda é o GitHub Actions.
