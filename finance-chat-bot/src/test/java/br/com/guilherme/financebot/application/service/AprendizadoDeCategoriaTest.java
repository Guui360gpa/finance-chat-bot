package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.categorizacao.CategorizadorEmCamadas;
import br.com.guilherme.financebot.application.categorizacao.DicionarioPadraoStrategy;
import br.com.guilherme.financebot.application.categorizacao.RegraDoUsuarioStrategy;
import br.com.guilherme.financebot.application.parser.ComandoParser;
import br.com.guilherme.financebot.application.parser.GastoRegexParser;
import br.com.guilherme.financebot.application.parser.InterpretadorMensagem;
import br.com.guilherme.financebot.application.port.in.EscolhaDeCategoria;
import br.com.guilherme.financebot.application.port.in.EscolherCategoriaUseCase;
import br.com.guilherme.financebot.application.port.in.MensagemRecebida;
import br.com.guilherme.financebot.application.port.in.PedidoDeTroca;
import br.com.guilherme.financebot.application.port.in.PedirTrocaDeCategoriaUseCase;
import br.com.guilherme.financebot.application.port.in.ProcessarMensagemUseCase;
import br.com.guilherme.financebot.domain.service.CalculadoraOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.testsupport.AlertaEnviadoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.CategoriaRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.NotificadorFalso;
import br.com.guilherme.financebot.testsupport.OrcamentoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.PublicadorDeEventosFalso;
import br.com.guilherme.financebot.testsupport.RegraCategoriaRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.TransacaoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.UsuarioRepositoryEmMemoria;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A promessa da Etapa 2, de ponta a ponta: o bot pergunta uma vez, aprende com o toque e não
 * pergunta de novo. Usa as classes reais da aplicação e troca só o que é externo (banco e Telegram).
 */
class AprendizadoDeCategoriaTest {

    private static final long GUILHERME = 999L;
    private static final long OUTRA_PESSOA = 888L;

    private final UsuarioRepositoryEmMemoria usuarios = new UsuarioRepositoryEmMemoria();
    private final CategoriaRepositoryEmMemoria categorias = new CategoriaRepositoryEmMemoria();
    private final RegraCategoriaRepositoryEmMemoria regras = new RegraCategoriaRepositoryEmMemoria();
    private final TransacaoRepositoryEmMemoria transacoes = new TransacaoRepositoryEmMemoria();
    private final OrcamentoRepositoryEmMemoria orcamentos = new OrcamentoRepositoryEmMemoria();
    private final ConsultarImpactoNoOrcamento consultarImpacto =
            new ConsultarImpactoNoOrcamento(orcamentos, transacoes, categorias, new CalculadoraOrcamento());
    private final NotificadorFalso notificador = new NotificadorFalso();
    private final Clock clock = Clock.fixed(Instant.parse("2026-03-01T15:00:00Z"), ZoneOffset.UTC);

    private final ProcessarMensagemUseCase processarMensagem = new ProcessarMensagemService(
            new ObterOuCriarUsuario(usuarios, categorias, clock),
            new InterpretadorMensagem(List.of(new ComandoParser(), new GastoRegexParser())),
            new RegistrarTransacaoService(transacoes,
                    new CategorizadorEmCamadas(List.of(
                            new RegraDoUsuarioStrategy(regras), new DicionarioPadraoStrategy(categorias))),
                    categorias, consultarImpacto, notificador, new PublicadorDeEventosFalso(), clock),
            new ConsultarExtratoDoDiaService(transacoes),
            new GerarResumoService(transacoes, categorias, orcamentos, new CalculadoraOrcamento()),
            new ListarCategoriasService(categorias, regras),
            new CriarCategoriaService(categorias),
            new DefinirOrcamentoService(categorias, orcamentos, new AlertaEnviadoRepositoryEmMemoria()),
            new DesfazerUltimaTransacaoService(transacoes, consultarImpacto,
                    new AlertaEnviadoRepositoryEmMemoria(), notificador, clock),
            notificador);

    private final EscolherCategoriaUseCase escolherCategoria =
            new EscolherCategoriaService(usuarios, transacoes, categorias, regras, consultarImpacto, notificador,
                    new PublicadorDeEventosFalso());

    private final PedirTrocaDeCategoriaUseCase pedirTroca =
            new PedirTrocaDeCategoriaService(usuarios, transacoes, categorias, notificador);

    private void escrever(long quem, String texto) {
        processarMensagem.processar(new MensagemRecebida(1L, quem, "Alguém", texto, clock.instant()));
    }

    /** Toca num dos botões da última pergunta, como o usuário faria. */
    private void tocarEm(long quem, String nomeDaCategoria) {
        NotificadorFalso.Pergunta pergunta = notificador.perguntas().getLast();
        Categoria opcao = pergunta.opcoes().stream()
                .filter(c -> c.getNome().equals(nomeDaCategoria)).findFirst().orElseThrow();
        escolherCategoria.escolher(new EscolhaDeCategoria(2L, quem, pergunta.transacaoId(), opcao.getId()));
    }

    /** Toca em "Trocar categoria" na última confirmação que trouxe o botão. */
    private void tocarEmTrocarCategoria(long quem) {
        pedirTroca.pedir(new PedidoDeTroca(3L, quem, notificador.trocasOferecidas().getLast()));
    }

    private String categoriaDaUltimaTransacao() {
        var ultima = transacoes.todas().getLast();
        return categorias.buscarPorId(ultima.getUsuarioId(), ultima.getCategoriaId()).orElseThrow().getNome();
    }

    @Test
    void palavraCorrigidaEhCategorizadaSozinhaNaVezSeguinte() {
        escrever(GUILHERME, "paguei 32 na padaria do zé");
        assertThat(notificador.perguntas()).hasSize(1);
        tocarEm(GUILHERME, "Alimentação");

        escrever(GUILHERME, "gastei 10 na Padaria da esquina");

        assertThat(notificador.perguntas()).hasSize(1); // não perguntou de novo
        assertThat(transacoes.todas()).hasSize(2);
        assertThat(categoriaDaUltimaTransacao()).isEqualTo("Alimentação");
        assertThat(notificador.enviados().getLast().mensagem()).endsWith("Categoria: Alimentação.");
    }

    @Test
    void valeAUltimaCorrecao() {
        escrever(GUILHERME, "paguei 32 na padaria");
        tocarEm(GUILHERME, "Lazer");
        tocarEm(GUILHERME, "Alimentação");

        escrever(GUILHERME, "gastei 10 na padaria");

        assertThat(categoriaDaUltimaTransacao()).isEqualTo("Alimentação");
    }

    @Test
    void oQueUmaPessoaEnsinaNaoValeParaOutra() {
        escrever(GUILHERME, "paguei 32 na padaria");
        tocarEm(GUILHERME, "Alimentação");

        escrever(OUTRA_PESSOA, "gastei 10 na padaria");

        assertThat(notificador.perguntas()).hasSize(2);
        assertThat(transacoes.todas().getLast().getCategoriaId()).isNull();
    }

    @Test
    void corrigeOQueODicionarioErrouEAprende() {
        escrever(GUILHERME, "gastei 25 uber até o mercado");
        assertThat(categoriaDaUltimaTransacao()).isEqualTo("Alimentação"); // o dicionário errou

        tocarEmTrocarCategoria(GUILHERME);
        tocarEm(GUILHERME, "Transporte");
        assertThat(categoriaDaUltimaTransacao()).isEqualTo("Transporte");

        escrever(GUILHERME, "gastei 30 uber até o mercado");
        assertThat(transacoes.todas()).hasSize(2);
        assertThat(categoriaDaUltimaTransacao()).isEqualTo("Transporte");
    }

    @Test
    void aCorrecaoValeMesmoQuandoOutraRegraMaisLongaTambemCasa() {
        escrever(GUILHERME, "paguei 32 na padaria");
        tocarEm(GUILHERME, "Alimentação");

        escrever(GUILHERME, "paguei 15 lanche na padaria");
        tocarEmTrocarCategoria(GUILHERME);
        tocarEm(GUILHERME, "Lazer");

        escrever(GUILHERME, "paguei 18 lanche na padaria");
        assertThat(categoriaDaUltimaTransacao()).isEqualTo("Lazer");
        escrever(GUILHERME, "paguei 9 na padaria");
        assertThat(categoriaDaUltimaTransacao()).isEqualTo("Alimentação"); // a regra antiga continua
    }
}
