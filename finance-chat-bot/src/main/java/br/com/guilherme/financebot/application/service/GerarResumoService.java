package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.GerarResumoUseCase;
import br.com.guilherme.financebot.application.port.out.CategoriaRepository;
import br.com.guilherme.financebot.application.port.out.OrcamentoRepository;
import br.com.guilherme.financebot.application.port.out.TransacaoRepository;
import br.com.guilherme.financebot.domain.model.Extrato;
import br.com.guilherme.financebot.domain.model.ResumoMensal;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.service.CalculadoraOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.GastoPorCategoria;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;
import br.com.guilherme.financebot.domain.valueobject.Periodo;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Junta as transações, as categorias e os orçamentos do usuário no resumo de um mês.
 *
 * São sempre três consultas, seja qual for o número de categorias: buscar o orçamento de cada uma
 * dentro do laço faria uma consulta a mais por categoria (o problema "N+1").
 *
 * Não usa Clock: quem chama informa o mês. O /resumo pede o atual, e o relatório do dia 1, o anterior.
 */
public class GerarResumoService implements GerarResumoUseCase {

    private final TransacaoRepository transacoes;
    private final CategoriaRepository categorias;
    private final OrcamentoRepository orcamentos;
    private final CalculadoraOrcamento calculadora;

    public GerarResumoService(TransacaoRepository transacoes, CategoriaRepository categorias,
                              OrcamentoRepository orcamentos, CalculadoraOrcamento calculadora) {
        this.transacoes = Objects.requireNonNull(transacoes, "transacoes não pode ser nulo");
        this.categorias = Objects.requireNonNull(categorias, "categorias não pode ser nulo");
        this.orcamentos = Objects.requireNonNull(orcamentos, "orcamentos não pode ser nulo");
        this.calculadora = Objects.requireNonNull(calculadora, "calculadora não pode ser nula");
    }

    @Override
    public ResumoMensal gerar(Usuario usuario, YearMonth mes) {
        Objects.requireNonNull(usuario, "usuario não pode ser nulo");
        Objects.requireNonNull(mes, "mes não pode ser nulo");

        Periodo periodo = Periodo.doMes(mes, usuario.getFusoHorario());
        Extrato extrato = new Extrato(
                transacoes.listarNoPeriodo(usuario.getId(), periodo.inicio(), periodo.fim()));
        Map<Long, Orcamento> orcamentoPorCategoria = orcamentos.listarPorUsuario(usuario.getId()).stream()
                .collect(Collectors.toMap(Orcamento::getCategoriaId, Function.identity()));

        List<GastoPorCategoria> linhas = new ArrayList<>();
        for (Categoria categoria : categorias.listarPorUsuario(usuario.getId())) {
            Optional<Orcamento> orcamento = Optional.ofNullable(orcamentoPorCategoria.get(categoria.getId()));
            Dinheiro gasto = gastoNaCategoria(extrato, categoria.getId());
            if (gasto.ehPositivo() || orcamento.isPresent()) {
                linhas.add(new GastoPorCategoria(Optional.of(categoria), gasto,
                        orcamento.map(o -> calculadora.calcular(o, extrato.transacoes()))));
            }
        }
        Dinheiro semCategoria = gastoNaCategoria(extrato, null);
        if (semCategoria.ehPositivo()) {
            linhas.add(new GastoPorCategoria(Optional.empty(), semCategoria, Optional.empty()));
        }
        return new ResumoMensal(mes, extrato, linhas);
    }

    /** @param categoriaId null = "Sem categoria" */
    private static Dinheiro gastoNaCategoria(Extrato extrato, Long categoriaId) {
        return extrato.transacoes().stream()
                .filter(Transacao::ehDespesa)
                .filter(t -> Objects.equals(t.getCategoriaId(), categoriaId))
                .map(Transacao::getValor)
                .reduce(Dinheiro.zero(), Dinheiro::somar);
    }
}
