<div align="center">

# Finance Chat Bot

### Suas finanças pessoais, resolvidas numa conversa.

*Mande uma mensagem como você mandaria para um amigo. O bot anota, organiza e avisa quando o orçamento apertar.*

![Telegram](https://img.shields.io/badge/Canal-Telegram-26A5E4?style=for-the-badge&logo=telegram&logoColor=white)
![Status](https://img.shields.io/badge/Status-em%20desenvolvimento-orange?style=for-the-badge)
![Custo](https://img.shields.io/badge/Custo-zero-brightgreen?style=for-the-badge)
![Licença](https://img.shields.io/badge/Licen%C3%A7a-Apache%202.0-blue?style=for-the-badge)

<img src="docs/mockup-registro.svg" alt="Conversa com o Finance Chat Bot registrando gastos" width="320">

</div>

---

## A ideia

Quase todo mundo já tentou controlar os gastos e desistiu. Planilha esquecida, aplicativo cheio de telas, categorias para preencher, botões para clicar. O controle financeiro morre porque **dá trabalho demais registrar**.

O Finance Chat Bot parte de uma pergunta simples: e se registrar um gasto fosse tão fácil quanto mandar uma mensagem?

```
gastei 45 no mercado
```

Pronto. O bot entende, guarda, coloca na categoria certa e, se ela tiver um orçamento, mostra quanto dele já foi. Sem abrir app, sem planilha, sem formulário.

## Para quem é

- Para quem **quer saber para onde o dinheiro vai**, mas não tem paciência para planilhas.
- Para quem já **tentou apps de finanças e abandonou** depois de duas semanas.
- Para quem fala do jeito brasileiro: *"uber 23,50"*, *"paguei 89,90 na farmácia ontem"*, *"R$ 1.200 de aluguel"*.
- Para quem prefere **ter os próprios dados** em vez de entregá-los a terceiros.

## O que o bot faz

| | |
|---|---|
| **Anota por texto livre** | Escreva despesas e receitas do seu jeito, o bot entende. |
| **Organiza sozinho** | Coloca cada gasto na categoria certa e **aprende com as suas correções**. |
| **Cuida do orçamento** | Defina um limite por categoria e receba um aviso ao chegar em 80% e em 100%. |
| **Mostra o panorama** | Peça o resumo do mês a qualquer momento. |
| **Chega sem ser chamado** | No dia 1 de cada mês, a partir das 8h, um relatório completo do mês anterior aparece na conversa. |
| **Perdoa erros** | Registrou errado? Desfaça com um comando, sem perder o histórico. |

## Como funciona

> As telas abaixo são ilustrações. O texto das respostas do bot muda um pouco.

### Registrar um gasto e ver o impacto na hora

Cada mensagem recebe uma resposta clara. Quando o orçamento da categoria está perto do limite, o bot avisa na própria confirmação.

<div align="center">
<img src="docs/mockup-registro.svg" alt="Registro de despesas e receitas por mensagem" width="340">
</div>

### Um bot que aprende com você

Se o bot não souber a categoria, ele pergunta uma vez, com botões. A resposta vira regra, e na próxima vez ele já sabe.

<div align="center">
<img src="docs/mockup-categoria.svg" alt="Bot perguntando a categoria com botões e aprendendo a resposta" width="340">
</div>

### O relatório que chega sozinho

Todo dia 1, você recebe o retrato do mês: quanto entrou, quanto saiu, onde o dinheiro foi e como ficou em relação ao orçamento.

<div align="center">
<img src="docs/mockup-relatorio.svg" alt="Relatório mensal automático e comando de resumo" width="340">
</div>

## Por que isso importa

**Consistência vence perfeição.** O melhor método de controle financeiro é o que você realmente usa. Reduzindo o registro a uma frase, o hábito deixa de pesar.

**Saber é o primeiro passo.** Quem enxerga quanto gasta com delivery, transporte ou assinaturas consegue decidir o que mudar. O bot transforma gastos soltos em informação que você consegue usar.

**Avisar antes, não depois.** Descobrir no fim do mês que o orçamento estourou não ajuda. O alerta em 80% chega enquanto ainda dá tempo de ajustar.

**Feito para o Brasil.** Entende valores como `R$ 1.200,50`, datas como "ontem" e o jeito brasileiro de escrever.

**Seus dados, seu controle.** Cada pessoa pode rodar o próprio bot, com as informações no próprio banco de dados.

## Como rodar o seu

Você precisa do [Docker](https://docs.docker.com/get-started/get-docker/) e de uma conta no Telegram. O Java não é necessário, porque a compilação acontece dentro do Docker.

**1. Crie o bot no Telegram.** Converse com o [@BotFather](https://t.me/BotFather), envie `/newbot` e siga as perguntas. No fim ele entrega um token, que funciona como a senha do bot: quem tiver o token controla o bot.

**2. Baixe o projeto e crie o arquivo de configuração.**

```bash
git clone https://github.com/Guui360gpa/finance-chat-bot.git
cd finance-chat-bot
cp .env.example .env
```

**3. Preencha o `.env`** com o token e uma senha para o banco. Esse arquivo já está no `.gitignore`: nunca o envie para o Git.

| Variável | O que é |
|---|---|
| `TELEGRAM_BOT_TOKEN` | O token que o BotFather entregou. |
| `POSTGRES_PASSWORD` | A senha do banco. Você inventa. |
| `POSTGRES_DB` | O nome do banco. Pode deixar `financebot`. |
| `POSTGRES_USER` | O usuário do banco. Pode deixar `postgres`. |

Escolha as três do banco antes da primeira execução. O PostgreSQL só as lê quando cria o banco, então mudar depois impede o bot de se conectar.

**4. Suba o bot e o banco.**

```bash
docker compose up -d --build
```

A primeira vez demora alguns minutos, porque baixa as imagens e as dependências. Depois, abra a conversa com o seu bot e envie `/start`.

| Para | Use |
|---|---|
| Ver se está tudo de pé | `docker compose ps` |
| Acompanhar o log | `docker compose logs -f bot` |
| Parar, sem perder os dados | `docker compose down` |
| Atualizar para a versão mais nova | `git pull` e depois `docker compose up -d --build` |

> [!WARNING]
> Por enquanto, qualquer pessoa que encontrar o seu bot no Telegram consegue usá-lo. Ela não vê os seus dados, mas os dela ficam gravados no seu banco.

## Comandos

Para registrar, basta escrever: `gastei 45 no mercado`, `uber 23,50`, `recebi 3000 salário`. Sem verbo, o bot entende que é uma despesa.

| Comando | O que faz |
|---|---|
| `/hoje` | Mostra o que você registrou hoje. |
| `/resumo` | Mostra como está o seu mês até agora. |
| `/categorias` | Mostra as categorias e as palavras que o bot aprendeu com você. |
| `/categorias nova Pets` | Cria uma categoria sua. |
| `/orcamento alimentação 800` | Define quanto você quer gastar por mês numa categoria. |
| `/desfazer` | Desfaz a última transação que você registrou. |
| `/ajuda` | Mostra os exemplos e os comandos. |

## Tecnologias

<div align="center">

<img src="https://skillicons.dev/icons?i=java,spring,postgres,docker,githubactions,maven,git,idea&perline=8" alt="Java, Spring, PostgreSQL, Docker, GitHub Actions, Maven, Git e IntelliJ IDEA">

<br><br>

![Java](https://img.shields.io/badge/Java-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=flat-square&logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white)
![Telegram](https://img.shields.io/badge/Telegram-26A5E4?style=flat-square&logo=telegram&logoColor=white)
![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-2088FF?style=flat-square&logo=githubactions&logoColor=white)

</div>

## Arquitetura

O projeto segue a **arquitetura hexagonal** (*ports and adapters*). As regras de negócio ficam no centro, em Java puro, e não sabem que o Telegram, o Spring ou o PostgreSQL existem. O centro declara interfaces (*ports*) e a borda as conecta à tecnologia (*adapters*).

```mermaid
flowchart LR
    TG([Telegram])
    DB[(PostgreSQL)]

    subgraph entrada["adapter/in"]
        POLL["Long polling"]
        CRON["Agendamento do relatório"]
    end

    subgraph centro["Java puro"]
        APP["application<br/>casos de uso, interpretação das mensagens<br/>e categorização"]
        DOM["domain<br/>dinheiro, transação e orçamento"]
    end

    subgraph saida["adapter/out"]
        JPA["Repositórios JPA"]
        NOT["Notificador"]
    end

    TG -->|mensagens| POLL
    POLL -->|port/in| APP
    CRON -->|port/in| APP
    APP --> DOM
    APP -->|port/out| JPA
    APP -->|port/out| NOT
    JPA --> DB
    NOT -->|respostas| TG
```

- **Sem servidor exposto.** O bot pergunta ao Telegram se há mensagens (*long polling*), então roda em casa, sem abrir portas nem ter domínio.
- **Sem registro em dobro.** Cada mensagem tem um número, e o bot guarda os que já tratou. Se o Telegram reenviar uma, ela é ignorada.
- **Sem erro de arredondamento.** Dinheiro é `BigDecimal`, nunca `double`.
- **Regras vigiadas.** Um teste com ArchUnit falha se o centro passar a depender da borda.

O [guia da estrutura de pacotes](finance-chat-bot/ESTRUTURA_PACOTES.md) explica o que vai em cada pasta. As [decisões de arquitetura](docs/adr/README.md) contam por que o projeto é assim.

## Para desenvolver

Você precisa do Java 21 e do Docker.

1. Suba só o banco, com `docker compose up -d postgres`. Dois bots com o mesmo token não funcionam juntos: o Telegram recusa com o erro 409. Se o bot já estiver no Docker, pare-o com `docker compose stop bot`.
2. Rode a classe `FinanceChatBotApplication` na sua IDE. Ela lê o mesmo `.env`.
3. Rode os testes na pasta `finance-chat-bot`, com `.\mvnw.cmd verify` no Windows ou `sh mvnw verify` no Linux e no macOS. Eles criam um PostgreSQL temporário no Docker e não tocam no seu banco. O relatório de cobertura fica em `target/site/jacoco/index.html`.

Fora do Docker, o `.env` também aceita estas variáveis opcionais:

| Variável | Padrão | O que é |
|---|---|---|
| `DB_HOST` | `localhost` | Endereço do banco. |
| `DB_PORT` | `5433` | Porta do banco. |
| `RELATORIO_CRON` | `0 0 * * * *` | De quanto em quanto tempo o bot confere se há relatório para enviar. Use `-` para desligar. |

## Privacidade e LGPD

O bot guarda, no banco de quem o roda:

- o seu id e o seu nome no Telegram;
- as transações, com o **texto original** da mensagem;
- as suas categorias, os orçamentos e as palavras que ele aprendeu.

Vale saber:

- **O Telegram também vê as mensagens.** Conversas com bots não têm criptografia de ponta a ponta. Não envie senhas nem dados de cartão.
- **`/desfazer` não apaga.** A transação sai das contas, mas continua no banco.
- **Ainda não há um comando para apagar os seus dados.** Quem roda o bot pode apagar tudo, de todos os usuários e sem volta, com `docker compose down -v`.

Usar o bot só para as suas próprias finanças é uso particular, e a LGPD ([Lei 13.709/2018, art. 4º, I](https://www.planalto.gov.br/ccivil_03/_ato2015-2018/2018/lei/l13709.htm)) não se aplica a ele. Se você abrir o seu bot para outras pessoas, a situação pode mudar: você passa a guardar dados pessoais delas e pode ter de cumprir a lei, por exemplo informando o que guarda e apagando os dados quando alguém pedir. Este aviso é informativo e não substitui orientação jurídica.

## Status do projeto

Em desenvolvimento, por etapas:

- [x] Bot respondendo no Telegram
- [x] Registro de gastos e receitas por mensagem
- [x] Categorias automáticas que aprendem com o uso
- [x] Orçamento com alertas
- [x] Resumo e relatório mensal automático
- [ ] Polimento: limitar quem usa o bot, backup e publicação

## Ideias para o futuro

Gastos recorrentes (aluguel, assinaturas), importação de extrato bancário, relatório em PDF com gráficos, entendimento de mensagens ainda mais livres com IA e suporte a outros canais, como o WhatsApp.

## Autor

Feito por **Guilherme Paiva Alves**  
GitHub: [@Guui360gpa](https://github.com/Guui360gpa)

## Licença

Distribuído sob a licença [Apache 2.0](LICENSE).
