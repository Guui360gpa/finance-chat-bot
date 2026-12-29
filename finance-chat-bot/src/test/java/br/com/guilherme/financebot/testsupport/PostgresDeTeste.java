package br.com.guilherme.financebot.testsupport;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Um PostgreSQL de verdade, num contêiner que nasce para o teste e some no fim dele. O banco em que você
 * usa o bot não é tocado. Para usar: {@code @Import(PostgresDeTeste.class)} e o Docker ligado.
 *
 * O @ServiceConnection entrega ao Spring o endereço, o usuário e a senha do contêiner, no lugar dos que
 * estão no application.yml. O Flyway roda as migrations nele, como faz no banco do bot.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresDeTeste {

    /** A mesma versão do docker-compose.yml: testar em outra poderia esconder uma diferença. */
    private static final String IMAGEM = "postgres:17";

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer(IMAGEM);
    }
}
