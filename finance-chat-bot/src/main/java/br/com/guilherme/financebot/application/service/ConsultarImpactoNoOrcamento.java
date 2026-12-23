package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.out.CategoriaRepository;
import br.com.guilherme.financebot.application.port.out.OrcamentoRepository;
import br.com.guilherme.financebot.application.port.out.TransacaoRepository;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.service.CalculadoraOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Soma os gastos do mês na categoria da transação e compara com o orçamento. É usado por quem
 * responde ao usuário e por quem decide os alertas, então os dois sempre mostram o mesmo número.
 *
 * O mês é o da TRANSAÇÃO, no fuso do usuário, e não o mês atual: um gasto de "ontem" registrado no
 * dia 1 conta para o mês anterior.
 */
public class ConsultarImpactoNoOrcamento {

    private final OrcamentoRepository orcamentos;
    private final TransacaoRepository transacoes;
    private final CategoriaRepository categorias;
    private final CalculadoraOrcamento calculadora;

    public ConsultarImpactoNoOrcamento(OrcamentoRepository orcamentos, TransacaoRepository transacoes,
                                       CategoriaRepository categorias, CalculadoraOrcamento calculadora) {
        this.orcamentos = Objects.requireNonNull(orcamentos, "orcamentos não pode ser nulo");
        this.transacoes = Objects.requireNonNull(transacoes, "transacoes não pode ser nulo");
        this.categorias = Objects.requireNonNull(categorias, "categorias não pode ser nulo");
        this.calculadora = Objects.requireNonNull(calculadora, "calculadora não pode ser nula");
    }

    /**
     * Vazio se a transação não mexe com orçamento nenhum: é receita, está sem categoria ou a categoria
     * não tem um limite definido.
     *
     * @param transacao já gravada, para entrar na soma do mês
     */
    Optional<ImpactoNoOrcamento> consultar(Usuario usuario, Transacao transacao) {
        Objects.requireNonNull(usuario, "usuario não pode ser nulo");
        Objects.requireNonNull(transacao, "transacao não pode ser nula");

        if (!transacao.ehDespesa() || transacao.getCategoriaId() == null) {
            return Optional.empty();
        }
        Optional<Orcamento> orcamento = orcamentos.buscarPorCategoria(usuario.getId(), transacao.getCategoriaId());
        if (orcamento.isEmpty()) {
            return Optional.empty(); // o caso mais comum: nem precisa somar o mês
        }
        Optional<Categoria> categoria = categorias.buscarPorId(usuario.getId(), transacao.getCategoriaId());
        YearMonth mes = YearMonth.from(transacao.getOcorridaEm().atZone(usuario.getFusoHorario()));

        return categoria.map(c -> new ImpactoNoOrcamento(orcamento.get(), c, mes,
                calculadora.calcular(orcamento.get(), transacoesDoMes(usuario, mes))));
    }

    /** Intervalo semiaberto [dia 1, dia 1 do mês seguinte), como no ConsultarExtratoDoDiaService. */
    private List<Transacao> transacoesDoMes(Usuario usuario, YearMonth mes) {
        ZoneId fuso = usuario.getFusoHorario();
        Instant inicio = mes.atDay(1).atStartOfDay(fuso).toInstant();
        Instant fim = mes.plusMonths(1).atDay(1).atStartOfDay(fuso).toInstant();
        return transacoes.listarNoPeriodo(usuario.getId(), inicio, fim);
    }
}
