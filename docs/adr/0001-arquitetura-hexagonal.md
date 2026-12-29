# 0001. Arquitetura hexagonal, com o centro em Java puro

- **Status:** aceito
- **Data:** 24/10/2026

## Contexto

O Telegram é o primeiro canal, mas o WhatsApp está nos planos. As regras de dinheiro, orçamento e interpretação de mensagens são a parte que mais importa, e precisam de testes rápidos, sem subir banco nem servidor.

## Decisão

Usar a arquitetura hexagonal (*ports and adapters*). As dependências só apontam para dentro: `adapter` conhece `application`, que conhece `domain`.

- `domain` e `application` são Java puro. O Lombok é a única exceção, porque só age na compilação.
- O centro declara interfaces (*ports*), como `TransacaoRepository` e `NotificadorPort`. A borda as implementa.
- `config` monta tudo. O `@Transactional` do fluxo de mensagens também fica lá, em classes como `ProcessarMensagemTransacional`, que embrulham o caso de uso (padrão Decorator).
- O `ArquiteturaTest` quebra o build se alguém desrespeitar a regra.

## Alternativas

- **Camadas tradicionais** (controller, service, repository): menos classes, mas a regra de negócio dependeria do Spring e do JPA.
- **Aceitar `@Service` e `@Transactional` em `application`:** é comum e mais prático. Ficou de fora porque o custo de evitar é pequeno: uma classe de configuração e poucos decorators.

## Consequências

- Um canal novo entra como outro adapter, sem mexer nas regras do domínio.
- Os casos de uso são testados com implementações em memória, em milissegundos.
- Há mais classes. As entidades JPA são separadas das classes do domínio, e os mappers convertem uma na outra.
- O `Usuario` ainda tem um `telegramId`. Um segundo canal vai exigir rever isso.
