package br.com.guilherme.financebot.application.port.in;

/** Porta de entrada: define o limite mensal de uma categoria, ou altera o que já existe. */
public interface DefinirOrcamentoUseCase {

    ResultadoOrcamento definir(DefinirOrcamentoComando comando);
}
