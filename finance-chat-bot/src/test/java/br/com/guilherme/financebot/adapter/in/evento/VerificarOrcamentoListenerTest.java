package br.com.guilherme.financebot.adapter.in.evento;

import br.com.guilherme.financebot.adapter.out.evento.SpringPublicadorDeEventos;
import br.com.guilherme.financebot.application.port.in.VerificarOrcamentoUseCase;
import br.com.guilherme.financebot.domain.event.EventoDeTransacao;
import br.com.guilherme.financebot.domain.event.TransacaoCategorizadaEvent;
import br.com.guilherme.financebot.domain.event.TransacaoRegistradaEvent;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.TipoTransacao;
import br.com.guilherme.financebot.domain.valueobject.Usuario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/** Spring de verdade, com as transações dele, mas sem banco: o gerenciador falso só finge abrir e fechar. */
class VerificarOrcamentoListenerTest {

    @Configuration
    @EnableTransactionManagement
    static class Config {
    }

    static class SemBanco extends AbstractPlatformTransactionManager {
        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transacao, TransactionDefinition definicao) {
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
        }
    }

    private final Usuario usuario = Usuario.reconstituir(1L, 999L, "Guilherme",
            ZoneId.of("America/Sao_Paulo"), Instant.parse("2026-01-01T00:00:00Z"));
    private final Transacao transacao = Transacao.registrar(1L, TipoTransacao.DESPESA, Dinheiro.de("45"), "mercado",
            Instant.parse("2026-03-01T15:00:00Z"), "m", Instant.parse("2026-03-01T15:00:00Z"));

    private final List<Transacao> verificadas = new ArrayList<>();
    private VerificarOrcamentoUseCase casoDeUso = (quem, qual) -> verificadas.add(qual);

    private AnnotationConfigApplicationContext spring;
    private TransactionTemplate noBanco;

    @BeforeEach
    void subirSpring() {
        spring = new AnnotationConfigApplicationContext();
        spring.register(Config.class, SpringPublicadorDeEventos.class, VerificarOrcamentoListener.class);
        spring.registerBean(PlatformTransactionManager.class, SemBanco::new);
        spring.registerBean(VerificarOrcamentoUseCase.class, () -> (quem, qual) -> casoDeUso.verificar(quem, qual));
        spring.refresh();
        noBanco = new TransactionTemplate(spring.getBean(PlatformTransactionManager.class));
    }

    @AfterEach
    void descerSpring() {
        spring.close();
    }

    private void publicar(EventoDeTransacao evento) {
        spring.getBean(SpringPublicadorDeEventos.class).publicar(evento);
    }

    @Test
    void verificaSoDepoisDoCommit() {
        noBanco.executeWithoutResult(status -> {
            publicar(new TransacaoRegistradaEvent(usuario, transacao));
            assertThat(verificadas).isEmpty();
        });

        assertThat(verificadas).containsExactly(transacao);
    }

    @Test
    void ouveTambemATrocaDeCategoria() {
        noBanco.executeWithoutResult(status -> publicar(new TransacaoCategorizadaEvent(usuario, transacao)));

        assertThat(verificadas).containsExactly(transacao);
    }

    @Test
    void registroDesfeitoNaoGeraVerificacao() {
        noBanco.executeWithoutResult(status -> {
            publicar(new TransacaoRegistradaEvent(usuario, transacao));
            status.setRollbackOnly();
        });

        assertThat(verificadas).isEmpty();
    }

    @Test
    void falhaNaVerificacaoNaoChegaAQuemRegistrou() {
        casoDeUso = (quem, qual) -> {
            throw new IllegalStateException("boom");
        };

        assertThatCode(() -> noBanco.executeWithoutResult(
                status -> publicar(new TransacaoRegistradaEvent(usuario, transacao)))).doesNotThrowAnyException();
    }
}
