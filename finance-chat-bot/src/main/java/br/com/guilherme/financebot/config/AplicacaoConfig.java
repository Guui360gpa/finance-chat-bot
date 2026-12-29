package br.com.guilherme.financebot.config;

import br.com.guilherme.financebot.application.categorizacao.CategorizadorEmCamadas;
import br.com.guilherme.financebot.application.categorizacao.CategorizadorStrategy;
import br.com.guilherme.financebot.application.categorizacao.DicionarioPadraoStrategy;
import br.com.guilherme.financebot.application.categorizacao.RegraDoUsuarioStrategy;
import br.com.guilherme.financebot.application.parser.ComandoParser;
import br.com.guilherme.financebot.application.parser.GastoRegexParser;
import br.com.guilherme.financebot.application.parser.InterpretadorMensagem;
import br.com.guilherme.financebot.application.port.in.ConsultarExtratoDoDiaUseCase;
import br.com.guilherme.financebot.application.port.in.CriarCategoriaUseCase;
import br.com.guilherme.financebot.application.port.in.DefinirOrcamentoUseCase;
import br.com.guilherme.financebot.application.port.in.DesfazerUltimaTransacaoUseCase;
import br.com.guilherme.financebot.application.port.in.EnviarRelatorioMensalUseCase;
import br.com.guilherme.financebot.application.port.in.EscolherCategoriaUseCase;
import br.com.guilherme.financebot.application.port.in.GerarResumoUseCase;
import br.com.guilherme.financebot.application.port.in.ListarCategoriasUseCase;
import br.com.guilherme.financebot.application.port.in.PedirTrocaDeCategoriaUseCase;
import br.com.guilherme.financebot.application.port.in.ProcessarMensagemUseCase;
import br.com.guilherme.financebot.application.port.in.RegistrarTransacaoUseCase;
import br.com.guilherme.financebot.application.port.in.VerificarOrcamentoUseCase;
import br.com.guilherme.financebot.application.port.out.AlertaEnviadoRepository;
import br.com.guilherme.financebot.application.port.out.CategoriaRepository;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.application.port.out.OrcamentoRepository;
import br.com.guilherme.financebot.application.port.out.PublicadorDeEventos;
import br.com.guilherme.financebot.application.port.out.RegraCategoriaRepository;
import br.com.guilherme.financebot.application.port.out.RelatorioEnviadoRepository;
import br.com.guilherme.financebot.application.port.out.TransacaoRepository;
import br.com.guilherme.financebot.application.port.out.UpdateProcessadoRepository;
import br.com.guilherme.financebot.application.port.out.UsuarioRepository;
import br.com.guilherme.financebot.application.service.*;
import br.com.guilherme.financebot.domain.service.CalculadoraOrcamento;
import br.com.guilherme.financebot.domain.service.CalendarioDoRelatorio;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;


/**
 * Montagem da aplicação: liga as classes Java puras às portas implementadas pelos adapters.
 * O ProcessarMensagemUseCase é o ÚNICO bean desse tipo; o serviço real fica escondido por dentro:
 *
 *   Transacional( Idempotente( ProcessarMensagemService ) )
 *
 * A transação fica por fora para englobar o registro do update_id e o tratamento da mensagem.
 */
@Configuration
public class AplicacaoConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    /** A ordem importa: o que o usuário ensinou vale mais do que o dicionário padrão. */
    @Bean
    CategorizadorStrategy categorizador(RegraCategoriaRepository regras, CategoriaRepository categorias) {
        return new CategorizadorEmCamadas(List.of(
                new RegraDoUsuarioStrategy(regras), new DicionarioPadraoStrategy(categorias)));
    }

    @Bean
    RegistrarTransacaoUseCase registrarTransacaoUseCase(TransacaoRepository transacoes,
                                                        CategorizadorStrategy categorizador,
                                                        CategoriaRepository categorias,
                                                        ConsultarImpactoNoOrcamento consultarImpacto,
                                                        NotificadorPort notificador,
                                                        PublicadorDeEventos eventos, Clock clock) {
        return new RegistrarTransacaoService(transacoes, categorizador, categorias, consultarImpacto,
                notificador, eventos, clock);
    }

    @Bean
    ConsultarExtratoDoDiaUseCase consultarExtratoDoDiaUseCase(TransacaoRepository transacoes) {
        return new ConsultarExtratoDoDiaService(transacoes);
    }

    @Bean
    GerarResumoUseCase gerarResumoUseCase(TransacaoRepository transacoes, CategoriaRepository categorias,
                                          OrcamentoRepository orcamentos) {
        return new GerarResumoService(transacoes, categorias, orcamentos, new CalculadoraOrcamento());
    }

    /** Chamado pelo RelatorioMensalScheduler. */
    @Bean
    EnviarRelatorioMensalUseCase enviarRelatorioMensalUseCase(UsuarioRepository usuarios,
                                                              GerarResumoUseCase gerarResumo,
                                                              RelatorioEnviadoRepository enviados,
                                                              NotificadorPort notificador, Clock clock) {
        return new EnviarRelatorioMensalService(usuarios, gerarResumo, new CalendarioDoRelatorio(),
                enviados, notificador, clock);
    }

    @Bean
    ListarCategoriasUseCase listarCategoriasUseCase(CategoriaRepository categorias, RegraCategoriaRepository regras) {
        return new ListarCategoriasService(categorias, regras);
    }

    @Bean
    CriarCategoriaUseCase criarCategoriaUseCase(CategoriaRepository categorias) {
        return new CriarCategoriaService(categorias);
    }

    @Bean
    DefinirOrcamentoUseCase definirOrcamentoUseCase(CategoriaRepository categorias, OrcamentoRepository orcamentos,
                                                    AlertaEnviadoRepository alertas) {
        return new DefinirOrcamentoService(categorias, orcamentos, alertas);
    }

    @Bean
    ConsultarImpactoNoOrcamento consultarImpactoNoOrcamento(OrcamentoRepository orcamentos,
                                                            TransacaoRepository transacoes,
                                                            CategoriaRepository categorias) {
        return new ConsultarImpactoNoOrcamento(orcamentos, transacoes, categorias, new CalculadoraOrcamento());
    }

    /** Chamado pelo VerificarOrcamentoListener, que já abre a própria transação. */
    @Bean
    VerificarOrcamentoUseCase verificarOrcamentoUseCase(ConsultarImpactoNoOrcamento consultarImpacto,
                                                        AlertaEnviadoRepository alertas, NotificadorPort notificador) {
        return new VerificarOrcamentoService(consultarImpacto, alertas, notificador);
    }

    @Bean
    DesfazerUltimaTransacaoUseCase desfazerUltimaTransacaoUseCase(TransacaoRepository transacoes,
                                                                  ConsultarImpactoNoOrcamento consultarImpacto,
                                                                  AlertaEnviadoRepository alertas,
                                                                  NotificadorPort notificador, Clock clock) {
        return new DesfazerUltimaTransacaoService(transacoes, consultarImpacto, alertas, notificador, clock);
    }

    @Bean
    ProcessarMensagemUseCase processarMensagemUseCase(UsuarioRepository usuarios,
                                                      CategoriaRepository categorias,
                                                      RegistrarTransacaoUseCase registrarTransacao,
                                                      ConsultarExtratoDoDiaUseCase consultarExtratoDoDia,
                                                      GerarResumoUseCase gerarResumo,
                                                      ListarCategoriasUseCase listarCategorias,
                                                      CriarCategoriaUseCase criarCategoria,
                                                      DefinirOrcamentoUseCase definirOrcamento,
                                                      DesfazerUltimaTransacaoUseCase desfazerUltima,
                                                      NotificadorPort notificador,
                                                      UpdateProcessadoRepository updates,
                                                      Clock clock) {
        var interpretador = new InterpretadorMensagem(List.of(new ComandoParser(), new GastoRegexParser()));
        var servico = new ProcessarMensagemService(
                new ObterOuCriarUsuario(usuarios, categorias, clock), interpretador, registrarTransacao,
                consultarExtratoDoDia, gerarResumo, listarCategorias, criarCategoria, definirOrcamento,
                desfazerUltima, notificador, clock);
        return new ProcessarMensagemTransacional(new ProcessarMensagemIdempotente(updates, servico));
    }

    /** Mesma montagem: Transacional( Idempotente( EscolherCategoriaService ) ). */
    @Bean
    EscolherCategoriaUseCase escolherCategoriaUseCase(UsuarioRepository usuarios,
                                                      TransacaoRepository transacoes,
                                                      CategoriaRepository categorias,
                                                      RegraCategoriaRepository regras,
                                                      ConsultarImpactoNoOrcamento consultarImpacto,
                                                      NotificadorPort notificador,
                                                      PublicadorDeEventos eventos,
                                                      UpdateProcessadoRepository updates) {
        var servico = new EscolherCategoriaService(usuarios, transacoes, categorias, regras,
                consultarImpacto, notificador, eventos);
        return new EscolherCategoriaTransacional(new EscolherCategoriaIdempotente(updates, servico));
    }

    /** Sem a camada Transacional: este caso de uso só pergunta, não há gravações para confirmar juntas. */
    @Bean
    PedirTrocaDeCategoriaUseCase pedirTrocaDeCategoriaUseCase(UsuarioRepository usuarios,
                                                              TransacaoRepository transacoes,
                                                              CategoriaRepository categorias,
                                                              NotificadorPort notificador,
                                                              UpdateProcessadoRepository updates) {
        return new PedirTrocaDeCategoriaIdempotente(updates,
                new PedirTrocaDeCategoriaService(usuarios, transacoes, categorias, notificador));
    }

}
