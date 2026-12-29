# Etapa 1: compila. Esta imagem tem Maven e JDK, e é descartada no fim.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src/main src/main
# O cache guarda as dependências entre um build e outro. Os testes ficam para o CI: eles precisam do Docker.
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -Dmaven.test.skip=true

# Etapa 2: só o Java para rodar (JRE) e o jar. É esta que vira a imagem do bot.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/finance-chat-bot-*.jar bot.jar
# Sem isto o processo rodaria como root dentro do contêiner.
USER nobody
ENTRYPOINT ["java", "-jar", "bot.jar"]
