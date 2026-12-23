package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.EscolhaDeCategoria;
import br.com.guilherme.financebot.application.port.out.NotificacaoFalhouException;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.domain.event.TransacaoCategorizadaEvent;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.service.CalculadoraOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;
import br.com.guilherme.financebot.domain.valueobject.RegraCategoria;
import br.com.guilherme.financebot.domain.valueobject.TipoTransacao;
import br.com.guilherme.financebot.domain.valueobject.Usuario;
import br.com.guilherme.financebot.testsupport.CategoriaRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.NotificadorFalso;
import br.com.guilherme.financebot.testsupport.NotificadorForaDoAr;
import br.com.guilherme.financebot.testsupport.OrcamentoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.PublicadorDeEventosFalso;
import br.com.guilherme.financebot.testsupport.RegraCategoriaRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.TransacaoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.UsuarioRepositoryEmMemoria;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class EscolherCategoriaServiceTest {

    private static final Instant AGORA = Instant.parse("2026-03-01T15:00:00Z");

    private final UsuarioRepositoryEmMemoria usuarios = new UsuarioRepositoryEmMemoria();
    private final TransacaoRepositoryEmMemoria transacoes = new TransacaoRepositoryEmMemoria();
    private final CategoriaRepositoryEmMemoria categorias = new CategoriaRepositoryEmMemoria();
    private final RegraCategoriaRepositoryEmMemoria regras = new RegraCategoriaRepositoryEmMemoria();
    private final OrcamentoRepositoryEmMemoria orcamentos = new OrcamentoRepositoryEmMemoria();
    private final ConsultarImpactoNoOrcamento consultarImpacto =
            new ConsultarImpactoNoOrcamento(orcamentos, transacoes, categorias, new CalculadoraOrcamento());
    private final NotificadorFalso notificador = new NotificadorFalso();
    private final PublicadorDeEventosFalso eventos = new PublicadorDeEventosFalso();

    // O fake de usuários ignora o id recebido e atribui 1, 2...
    private final Usuario dono = usuarios.salvar(Usuario.reconstituir(1L, 999L, "Guilherme", ZoneId.of("America/Sao_Paulo"), AGORA));
    private final Usuario outro = usuarios.salvar(Usuario.reconstituir(2L, 888L, "Outra pessoa", ZoneId.of("America/Sao_Paulo"), AGORA));
    private final Categoria alimentacao = categorias.adicionar(dono.getId(), "Alimentação");
    private final Categoria lazer = categorias.adicionar(dono.getId(), "Lazer");
    private final Categoria doOutro = categorias.adicionar(outro.getId(), "Alimentação");

    private Transacao gasto(String descricao) {
        return transacoes.salvar(Transacao.registrar(dono.getId(), TipoTransacao.DESPESA, Dinheiro.de("32"),
                descricao, AGORA, "original", AGORA));
    }

    private void tocar(Usuario quem, Transacao transacao, Categoria categoria) {
        tocar(notificador, quem.getTelegramId(), transacao, categoria);
    }

    private void tocar(NotificadorPort canal, long telegramId, Transacao transacao, Categoria categoria) {
        new EscolherCategoriaService(usuarios, transacoes, categorias, regras, consultarImpacto, canal, eventos)
                .escolher(new EscolhaDeCategoria(100, telegramId, transacao.getId(), categoria.getId()));
    }

    private Long categoriaGravada(Transacao transacao) {
        return transacoes.buscarPorId(transacao.getUsuarioId(), transacao.getId()).orElseThrow().getCategoriaId();
    }

    @Test
    void atualizaATransacaoAprendeARegraEConfirma() {
        Transacao padaria = gasto("padaria do zé");

        tocar(dono, padaria, alimentacao);

        assertThat(categoriaGravada(padaria)).isEqualTo(alimentacao.getId());
        assertThat(transacoes.todas()).hasSize(1);
        assertThat(regras.listarPorUsuario(dono.getId())).containsExactly(new RegraCategoria("padaria", alimentacao));
        assertThat(notificador.enviados()).containsExactly(new NotificadorFalso.Envio(dono,
                "Anotado! Da próxima vez, \"padaria\" já vai direto para Alimentação."));
    }

    @Test
    void tocarEmOutroBotaoCorrigeATransacaoEARegra() {
        Transacao padaria = gasto("padaria");

        tocar(dono, padaria, lazer);
        tocar(dono, padaria, alimentacao);

        assertThat(categoriaGravada(padaria)).isEqualTo(alimentacao.getId());
        assertThat(regras.listarPorUsuario(dono.getId())).containsExactly(new RegraCategoria("padaria", alimentacao));
    }

    @Test
    void aRespostaMostraOImpactoNoOrcamentoDaCategoriaNova() {
        orcamentos.salvar(Orcamento.novo(dono.getId(), lazer.getId(), Dinheiro.de("100")));
        Transacao cinema = gasto("cinema");

        tocar(dono, cinema, lazer);
        assertThat(notificador.enviados().getLast().mensagem()).isEqualTo(
                "Anotado! Da próxima vez, \"cinema\" já vai direto para Lazer."
                        + "\n\nVocê já gastou 32% do orçamento de Lazer de março (R$ 32,00 de R$ 100,00).");

        tocar(dono, cinema, alimentacao); // não tem orçamento
        assertThat(notificador.enviados().getLast().mensagem()).endsWith("direto para Alimentação.");
    }

    @Test
    void anunciaSoQuandoACategoriaMudaDeVerdade() {
        Transacao padaria = gasto("padaria");

        tocar(dono, padaria, lazer);
        tocar(dono, padaria, lazer);
        tocar(dono, padaria, alimentacao);

        assertThat(eventos.publicados())
                .allSatisfy(e -> assertThat(e).isInstanceOf(TransacaoCategorizadaEvent.class))
                .extracting(e -> e.transacao().getCategoriaId())
                .containsExactly(lazer.getId(), alimentacao.getId());
    }

    @Test
    void escolhaRecusadaNaoEhAnunciada() {
        tocar(outro, gasto("padaria"), doOutro);

        assertThat(eventos.publicados()).isEmpty();
    }

    @Test
    void naoMexeNaTransacaoDeOutraPessoa() {
        Transacao padaria = gasto("padaria");

        tocar(outro, padaria, doOutro);

        assertThat(categoriaGravada(padaria)).isNull();
        assertThat(regras.listarPorUsuario(outro.getId())).isEmpty();
        assertThat(notificador.enviados()).containsExactly(new NotificadorFalso.Envio(outro, Respostas.ESCOLHA_INVALIDA));
    }

    @Test
    void naoUsaACategoriaDeOutraPessoa() {
        Transacao padaria = gasto("padaria");

        tocar(dono, padaria, doOutro);

        assertThat(categoriaGravada(padaria)).isNull();
        assertThat(regras.listarPorUsuario(dono.getId())).isEmpty();
        assertThat(notificador.enviados()).containsExactly(new NotificadorFalso.Envio(dono, Respostas.ESCOLHA_INVALIDA));
    }

    @Test
    void transacaoDesfeitaNaoEhCategorizadaNemEnsinaNada() {
        Transacao padaria = gasto("padaria");
        padaria.desfazer(AGORA);
        transacoes.salvar(padaria);

        tocar(dono, padaria, alimentacao);

        assertThat(categoriaGravada(padaria)).isNull();
        assertThat(regras.listarPorUsuario(dono.getId())).isEmpty();
        assertThat(notificador.enviados()).containsExactly(new NotificadorFalso.Envio(dono, Respostas.TRANSACAO_DESFEITA));
    }

    @Test
    void semDescricaoCategorizaMasNaoCriaRegra() {
        Transacao semDescricao = gasto(null);

        tocar(dono, semDescricao, lazer);

        assertThat(categoriaGravada(semDescricao)).isEqualTo(lazer.getId());
        assertThat(regras.listarPorUsuario(dono.getId())).isEmpty();
        assertThat(notificador.enviados()).containsExactly(new NotificadorFalso.Envio(dono, "Anotado! Categoria: Lazer."));
    }

    @Test
    void ignoraQuemOBotNaoConhece() {
        Transacao padaria = gasto("padaria");

        tocar(notificador, 777L, padaria, alimentacao);

        assertThat(categoriaGravada(padaria)).isNull();
        assertThat(notificador.enviados()).isEmpty();
    }

    @Test
    void falhaAoConfirmarNaoDesfazAEscolha() {
        Transacao padaria = gasto("padaria");

        tocar(new NotificadorForaDoAr(new NotificacaoFalhouException("fora do ar")), dono.getTelegramId(), padaria, alimentacao);

        assertThat(categoriaGravada(padaria)).isEqualTo(alimentacao.getId());
    }
}
