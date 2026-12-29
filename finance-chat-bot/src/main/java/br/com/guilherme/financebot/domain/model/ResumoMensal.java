package br.com.guilherme.financebot.domain.model;

import br.com.guilherme.financebot.domain.valueobject.ConsumoOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.GastoPorCategoria;

import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * O panorama de um mês. Só tem números: o texto que vai para o usuário é montado em outro lugar, e
 * por isso o /resumo e o relatório do dia 1 podem usar o mesmo resumo com frases diferentes.
 *
 * @param porCategoria do maior gasto para o menor. Tem as categorias com gasto no mês e também as que
 *                     têm orçamento e não gastaram nada, porque essas ficaram dentro do limite.
 */
public record ResumoMensal(YearMonth mes, Extrato extrato, List<GastoPorCategoria> porCategoria) {

    public ResumoMensal {
        Objects.requireNonNull(mes, "mes não pode ser nulo");
        Objects.requireNonNull(extrato, "extrato não pode ser nulo");
        porCategoria = porCategoria.stream()
                .sorted(Comparator.comparing(GastoPorCategoria::gasto).reversed())
                .toList();
    }

    public Dinheiro receitas() {
        return extrato.totalReceitas();
    }

    public Dinheiro despesas() {
        return extrato.totalDespesas();
    }

    public Dinheiro saldo() {
        return extrato.saldo();
    }

    /** Sem nenhuma transação no mês, mesmo que existam orçamentos. */
    public boolean estaVazio() {
        return extrato.estaVazio();
    }

    public long categoriasComOrcamento() {
        return consumos().size();
    }

    public long categoriasDentroDoOrcamento() {
        return consumos().stream().filter(ConsumoOrcamento::dentroDoLimite).count();
    }

    private List<ConsumoOrcamento> consumos() {
        return porCategoria.stream().map(GastoPorCategoria::consumo).flatMap(Optional::stream).toList();
    }
}
