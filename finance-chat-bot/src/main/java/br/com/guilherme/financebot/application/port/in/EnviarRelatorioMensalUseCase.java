package br.com.guilherme.financebot.application.port.in;

/** Porta de entrada: manda a cada usuário o relatório do mês que acabou. */
public interface EnviarRelatorioMensalUseCase {

    void enviar();
}
