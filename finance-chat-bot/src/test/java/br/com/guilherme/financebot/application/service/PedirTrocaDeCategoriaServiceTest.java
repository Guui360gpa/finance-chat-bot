package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.PedidoDeTroca;
import br.com.guilherme.financebot.application.port.out.NotificacaoFalhouException;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.TipoTransacao;
import br.com.guilherme.financebot.domain.valueobject.Usuario;
import br.com.guilherme.financebot.testsupport.CategoriaRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.NotificadorFalso;
import br.com.guilherme.financebot.testsupport.NotificadorForaDoAr;
import br.com.guilherme.financebot.testsupport.TransacaoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.UpdateProcessadoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.UsuarioRepositoryEmMemoria;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class PedirTrocaDeCategoriaServiceTest {

    private static final Instant AGORA = Instant.parse("2026-03-01T15:00:00Z");

    private final UsuarioRepositoryEmMemoria usuarios = new UsuarioRepositoryEmMemoria();
    private final TransacaoRepositoryEmMemoria transacoes = new TransacaoRepositoryEmMemoria();
    private final CategoriaRepositoryEmMemoria categorias = new CategoriaRepositoryEmMemoria();
    private final NotificadorFalso notificador = new NotificadorFalso();

    private final Usuario dono = usuarios.salvar(Usuario.reconstituir(1L, 999L, "Guilherme", ZoneId.of("America/Sao_Paulo"), AGORA));
    private final Usuario outro = usuarios.salvar(Usuario.reconstituir(2L, 888L, "Outra pessoa", ZoneId.of("America/Sao_Paulo"), AGORA));
    private final Categoria alimentacao = categorias.adicionar(dono.getId(), "Alimentação");
    private final Categoria transporte = categorias.adicionar(dono.getId(), "Transporte");
    private final Categoria doOutro = categorias.adicionar(outro.getId(), "Lazer");

    private Transacao gasto(String descricao) {
        Transacao nova = Transacao.registrar(dono.getId(), TipoTransacao.DESPESA, Dinheiro.de("32"),
                descricao, AGORA, "original", AGORA);
        nova.categorizar(alimentacao.getId());
        return transacoes.salvar(nova);
    }

    private PedirTrocaDeCategoriaService servico(NotificadorPort canal) {
        return new PedirTrocaDeCategoriaService(usuarios, transacoes, categorias, canal);
    }

    private void pedir(long telegramId, Transacao transacao) {
        servico(notificador).pedir(new PedidoDeTroca(100, telegramId, transacao.getId()));
    }

    @Test
    void perguntaComAsCategoriasDoDonoEMostraAAtualSemMudarNada() {
        Transacao uber = gasto("uber até o mercado");

        pedir(999L, uber);

        assertThat(notificador.perguntas()).containsExactly(new NotificadorFalso.Pergunta(dono,
                "Qual é a categoria certa de \"uber até o mercado\"? Agora está em Alimentação.",
                uber.getId(), List.of(alimentacao, transporte)));
        assertThat(transacoes.todas()).singleElement()
                .satisfies(t -> assertThat(t.getCategoriaId()).isEqualTo(alimentacao.getId()));
    }

    @Test
    void semDescricaoPerguntaSemCitarNada() {
        pedir(999L, gasto(null));

        assertThat(notificador.perguntas()).singleElement().satisfies(p ->
                assertThat(p.mensagem()).isEqualTo("Qual é a categoria certa? Agora está em Alimentação."));
    }

    @Test
    void naoMostraATransacaoDeOutraPessoa() {
        pedir(888L, gasto("mercado"));

        assertThat(notificador.perguntas()).isEmpty();
        assertThat(notificador.enviados()).containsExactly(new NotificadorFalso.Envio(outro, Respostas.ESCOLHA_INVALIDA));
    }

    @Test
    void transacaoDesfeitaNaoAbreAPergunta() {
        Transacao mercado = gasto("mercado");
        mercado.desfazer(AGORA);
        transacoes.salvar(mercado);

        pedir(999L, mercado);

        assertThat(notificador.perguntas()).isEmpty();
        assertThat(notificador.enviados()).containsExactly(new NotificadorFalso.Envio(dono, Respostas.TRANSACAO_DESFEITA));
    }

    @Test
    void ignoraQuemOBotNaoConhece() {
        pedir(777L, gasto("mercado"));

        assertThat(notificador.perguntas()).isEmpty();
        assertThat(notificador.enviados()).isEmpty();
    }

    @Test
    void falhaDoTelegramNaoSobe() {
        Transacao mercado = gasto("mercado");
        var canal = new NotificadorForaDoAr(new NotificacaoFalhouException("fora do ar"));

        assertThatCode(() -> servico(canal).pedir(new PedidoDeTroca(100, 999L, mercado.getId())))
                .doesNotThrowAnyException();
    }

    @Test
    void oMesmoToqueReentreguePerguntaUmaVezSo() {
        Transacao mercado = gasto("mercado");
        var casoDeUso = new PedirTrocaDeCategoriaIdempotente(new UpdateProcessadoRepositoryEmMemoria(), servico(notificador));

        casoDeUso.pedir(new PedidoDeTroca(100, 999L, mercado.getId()));
        casoDeUso.pedir(new PedidoDeTroca(100, 999L, mercado.getId()));
        assertThat(notificador.perguntas()).hasSize(1);

        casoDeUso.pedir(new PedidoDeTroca(101, 999L, mercado.getId()));
        assertThat(notificador.perguntas()).hasSize(2);
    }
}
