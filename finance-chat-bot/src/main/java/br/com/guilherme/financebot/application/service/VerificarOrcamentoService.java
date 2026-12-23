package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.VerificarOrcamentoUseCase;
import br.com.guilherme.financebot.application.port.out.AlertaEnviadoRepository;
import br.com.guilherme.financebot.application.port.out.CategoriaRepository;
import br.com.guilherme.financebot.application.port.out.NotificacaoFalhouException;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.application.port.out.OrcamentoRepository;
import br.com.guilherme.financebot.application.port.out.TransacaoRepository;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.service.CalculadoraOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.ConsumoOrcamento;
import br.com.guilherme.financebot.domain.valueobject.NivelAlerta;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Caso de uso: soma os gastos do mês na categoria da transação e avisa se passou de 80% ou 100%.
 *
 * O mês é o da TRANSAÇÃO, no fuso do usuário, e não o mês atual: um gasto de "ontem" registrado no
 * dia 1 conta para o mês anterior.
 *
 * Cada nível é avisado uma vez só por mês. O alerta só é registrado DEPOIS de entregue: se o Telegram
 * estiver fora do ar, o próximo gasto tenta de novo.
 */
public class VerificarOrcamentoService implements VerificarOrcamentoUseCase {

    private static final System.Logger LOG = System.getLogger(VerificarOrcamentoService.class.getName());

    private final OrcamentoRepository orcamentos;
    private final TransacaoRepository transacoes;
    private final CategoriaRepository categorias;
    private final AlertaEnviadoRepository alertas;
    private final CalculadoraOrcamento calculadora;
    private final NotificadorPort notificador;

    public VerificarOrcamentoService(OrcamentoRepository orcamentos, TransacaoRepository transacoes,
                                     CategoriaRepository categorias, AlertaEnviadoRepository alertas,
                                     CalculadoraOrcamento calculadora, NotificadorPort notificador) {
        this.orcamentos = Objects.requireNonNull(orcamentos, "orcamentos não pode ser nulo");
        this.transacoes = Objects.requireNonNull(transacoes, "transacoes não pode ser nulo");
        this.categorias = Objects.requireNonNull(categorias, "categorias não pode ser nulo");
        this.alertas = Objects.requireNonNull(alertas, "alertas não pode ser nulo");
        this.calculadora = Objects.requireNonNull(calculadora, "calculadora não pode ser nula");
        this.notificador = Objects.requireNonNull(notificador, "notificador não pode ser nulo");
    }

    @Override
    public void verificar(Usuario usuario, Transacao transacao) {
        Objects.requireNonNull(usuario, "usuario não pode ser nulo");
        Objects.requireNonNull(transacao, "transacao não pode ser nula");

        if (!transacao.ehDespesa() || transacao.getCategoriaId() == null) {
            return; // receita não consome orçamento, e sem categoria não há orçamento para olhar
        }
        Optional<Orcamento> orcamento = orcamentos.buscarPorCategoria(usuario.getId(), transacao.getCategoriaId());
        Optional<Categoria> categoria = categorias.buscarPorId(usuario.getId(), transacao.getCategoriaId());
        if (orcamento.isEmpty() || categoria.isEmpty()) {
            return;
        }

        ZoneId fuso = usuario.getFusoHorario();
        YearMonth mes = YearMonth.from(transacao.getOcorridaEm().atZone(fuso));
        ConsumoOrcamento consumo = calculadora.calcular(orcamento.get(), transacoesDoMes(usuario, mes));
        consumo.nivelAlcancado()
                .filter(nivel -> !alertas.foiEnviado(orcamento.get().getId(), mes, nivel))
                .ifPresent(nivel -> {
                    if (notificar(usuario, Respostas.alertaOrcamento(categoria.get(), mes, consumo, nivel))) {
                        registrar(orcamento.get(), mes, nivel);
                    }
                });
    }

    /** Marca também os níveis abaixo: quem já soube dos 100% não precisa ouvir depois sobre os 80%. */
    private void registrar(Orcamento orcamento, YearMonth mes, NivelAlerta nivel) {
        nivel.ateAqui().forEach(ateEste -> alertas.registrar(orcamento.getId(), mes, ateEste));
    }

    /** Intervalo semiaberto [dia 1, dia 1 do mês seguinte), como no ConsultarExtratoDoDiaService. */
    private List<Transacao> transacoesDoMes(Usuario usuario, YearMonth mes) {
        ZoneId fuso = usuario.getFusoHorario();
        Instant inicio = mes.atDay(1).atStartOfDay(fuso).toInstant();
        Instant fim = mes.plusMonths(1).atDay(1).atStartOfDay(fuso).toInstant();
        return transacoes.listarNoPeriodo(usuario.getId(), inicio, fim);
    }

    /** Diz se a mensagem foi entregue. */
    private boolean notificar(Usuario usuario, String mensagem) {
        try {
            notificador.notificar(usuario, mensagem);
            return true;
        } catch (NotificacaoFalhouException e) {
            LOG.log(System.Logger.Level.WARNING,
                    "Não foi possível notificar o usuário " + usuario.getId() + ": " + e.getMessage());
            return false;
        }
    }
}
