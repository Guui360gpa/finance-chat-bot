package br.com.guilherme.financebot.domain.service;

import br.com.guilherme.financebot.domain.model.Extrato;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.ConsumoOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;

import java.util.List;
import java.util.Objects;

/**
 * Serviço de domínio: diz quanto de um orçamento já foi consumido.
 *
 * Só calcula. Não busca nada no banco nem avisa ninguém, por isso é testada sem Spring e sem fakes.
 */
public final class CalculadoraOrcamento {

    /**
     * @param transacoesDoMes as do mês do orçamento. Quem chama escolhe o período, porque o início
     *                        do mês depende do fuso do usuário. As que não são deste orçamento
     *                        (outra categoria, outro usuário, receitas, desfeitas) são ignoradas aqui.
     */
    public ConsumoOrcamento calcular(Orcamento orcamento, List<Transacao> transacoesDoMes) {
        Objects.requireNonNull(orcamento, "orcamento não pode ser nulo");
        Objects.requireNonNull(transacoesDoMes, "transacoesDoMes não pode ser nulo");

        List<Transacao> doOrcamento = transacoesDoMes.stream()
                .filter(t -> orcamento.getUsuarioId().equals(t.getUsuarioId()))
                .filter(t -> orcamento.getCategoriaId().equals(t.getCategoriaId())) // categoria nula = "Sem categoria"
                .toList();

        // O Extrato já descarta as desfeitas e separa despesas de receitas.
        return new ConsumoOrcamento(orcamento.getLimite(), new Extrato(doOrcamento).totalDespesas());
    }
}
