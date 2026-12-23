package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.ConsumoOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;

import java.time.YearMonth;

/** Como ficou o orçamento de uma categoria, num mês, depois de uma transação. */
record ImpactoNoOrcamento(Orcamento orcamento, Categoria categoria, YearMonth mes, ConsumoOrcamento consumo) {
}
