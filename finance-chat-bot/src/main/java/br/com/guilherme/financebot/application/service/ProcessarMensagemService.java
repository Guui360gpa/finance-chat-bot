package br.com.guilherme.financebot.application.service;


import br.com.guilherme.financebot.application.parser.*;
import br.com.guilherme.financebot.application.port.in.*;
import br.com.guilherme.financebot.application.port.out.NotificacaoFalhouException;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;
import java.util.Optional;

/**
 * Fluxo de entrada: resolve o usuário, interpreta o texto e despacha para o caso de uso certo.
 * Como MensagemInterpretada é selada, o switch abaixo é exaustivo: se um novo tipo de resultado
 * for criado, o código deixa de compilar até ele ser tratado aqui.
 *
 * Falha ao notificar nunca desfaz o que já foi feito: é registrada em log e o processamento
 * segue. (Quem chama dentro de @Transactional não vê a exceção, então não há rollback.)
 */
public class ProcessarMensagemService implements ProcessarMensagemUseCase {

    private static final System.Logger LOG = System.getLogger(ProcessarMensagemService.class.getName());

    private final ObterOuCriarUsuario obterOuCriarUsuario;
    private final InterpretadorMensagem interpretador;
    private final RegistrarTransacaoUseCase registrarTransacao;
    private final ConsultarExtratoDoDiaUseCase consultarExtratoDoDia;
    private final GerarResumoUseCase gerarResumo;
    private final ListarCategoriasUseCase listarCategorias;
    private final CriarCategoriaUseCase criarCategoria;
    private final DefinirOrcamentoUseCase definirOrcamento;
    private final DesfazerUltimaTransacaoUseCase desfazerUltima;
    private final NotificadorPort notificador;

    public ProcessarMensagemService(ObterOuCriarUsuario obterOuCriarUsuario,
                                    InterpretadorMensagem interpretador,
                                    RegistrarTransacaoUseCase registrarTransacao,
                                    ConsultarExtratoDoDiaUseCase consultarExtratoDoDia,
                                    GerarResumoUseCase gerarResumo,
                                    ListarCategoriasUseCase listarCategorias,
                                    CriarCategoriaUseCase criarCategoria,
                                    DefinirOrcamentoUseCase definirOrcamento,
                                    DesfazerUltimaTransacaoUseCase desfazerUltima,
                                    NotificadorPort notificador) {
        this.obterOuCriarUsuario = Objects.requireNonNull(obterOuCriarUsuario);
        this.interpretador = Objects.requireNonNull(interpretador);
        this.registrarTransacao = Objects.requireNonNull(registrarTransacao);
        this.consultarExtratoDoDia = Objects.requireNonNull(consultarExtratoDoDia);
        this.gerarResumo = Objects.requireNonNull(gerarResumo);
        this.listarCategorias = Objects.requireNonNull(listarCategorias);
        this.criarCategoria = Objects.requireNonNull(criarCategoria);
        this.definirOrcamento = Objects.requireNonNull(definirOrcamento);
        this.desfazerUltima = Objects.requireNonNull(desfazerUltima);
        this.notificador = Objects.requireNonNull(notificador);
    }

    @Override
    public void processar(MensagemRecebida mensagem) {
        Objects.requireNonNull(mensagem, "mensagem não pode ser nula");

        Usuario usuario = obterOuCriarUsuario.executar(mensagem.telegramId(), mensagem.nome());
        // O dia em que a pessoa escreveu, e não o dia em que o bot leu: se ele passou a noite desligado, o
        // gasto das 23h continua sendo de ontem.
        LocalDate hoje = LocalDate.ofInstant(mensagem.enviadaEm(), usuario.getFusoHorario());
        MensagemInterpretada interpretada = interpretador.interpretar(mensagem.texto(), hoje);

        try {
            switch (interpretada) {
                case GastoInterpretado gasto -> tratarGasto(usuario, mensagem, gasto);
                case MensagemIncompleta incompleta ->
                        notificador.notificar(usuario, Respostas.valorSemDescricao(incompleta.valor()));
                case ComandoInterpretado comando -> tratarComando(usuario, comando, hoje);
                case NaoReconhecida naoReconhecida -> notificador.notificar(usuario, Respostas.AJUDA);
            }
        } catch (NotificacaoFalhouException e) {
            LOG.log(System.Logger.Level.WARNING, "Não foi possível notificar o usuário " + usuario.getId() + ": " + e.getMessage());
        }
    }

    private void tratarGasto(Usuario usuario, MensagemRecebida mensagem, GastoInterpretado gasto) {
        if (gasto.valor().ehMaiorQue(Transacao.VALOR_MAXIMO)) {
            notificador.notificar(usuario, Respostas.valorAcimaDoLimite());
            return;
        }
        registrarTransacao.registrar(new RegistrarTransacaoComando(usuario, gasto.tipo(), gasto.valor(),
                gasto.descricao(), gasto.data(), mensagem.texto()));
    }

    private void tratarComando(Usuario usuario, ComandoInterpretado interpretado, LocalDate hoje) {
        switch (interpretado.comando()) {
            case AJUDA -> notificador.notificar(usuario, Respostas.AJUDA);
            case HOJE -> notificador.notificar(usuario,
                    Respostas.extratoDoDia(hoje, consultarExtratoDoDia.consultar(usuario, hoje)));
            case RESUMO -> notificador.notificar(usuario,
                    Respostas.resumoAteAgora(gerarResumo.gerar(usuario, YearMonth.from(hoje))));
            case CATEGORIAS -> notificador.notificar(usuario, tratarCategorias(usuario, interpretado.argumentos()));
            case ORCAMENTO -> notificador.notificar(usuario, tratarOrcamento(usuario, interpretado.argumentos()));
            case DESFAZER -> desfazerUltima.desfazer(usuario);
            // Hoje todos estão acima. Sem isto, um comando novo no enum seria ignorado em silêncio.
            default -> notificador.notificar(usuario, Respostas.COMANDO_INDISPONIVEL);
        }
    }

    /** Devolve a resposta para o usuário. */
    private String tratarCategorias(Usuario usuario, String argumentos) {
        if (argumentos.isEmpty()) {
            return Respostas.categorias(listarCategorias.listar(usuario));
        }
        return ArgumentosCategorias.nomeDaNova(argumentos)
                .map(nome -> Respostas.novaCategoria(criarCategoria.criar(usuario, nome)))
                .orElse(Respostas.COMO_USAR_CATEGORIAS);
    }

    /** Devolve a resposta para o usuário. */
    private String tratarOrcamento(Usuario usuario, String argumentos) {
        Optional<ArgumentosOrcamento> lidos = ArgumentosOrcamento.interpretar(argumentos);
        if (lidos.isEmpty()) {
            return Respostas.COMO_USAR_ORCAMENTO;
        }
        if (lidos.get().limite().ehMaiorQue(Transacao.VALOR_MAXIMO)) { // mesmo tamanho de coluna: NUMERIC(12,2)
            return Respostas.valorAcimaDoLimite();
        }
        return Respostas.orcamento(definirOrcamento.definir(
                new DefinirOrcamentoComando(usuario, lidos.get().categoria(), lidos.get().limite())));
    }
}
