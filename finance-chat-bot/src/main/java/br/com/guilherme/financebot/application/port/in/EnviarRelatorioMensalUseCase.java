package br.com.guilherme.financebot.application.port.in;

/**
 * Porta de entrada: manda o relatório do mês que acabou a cada usuário para quem está na hora de receber.
 * Deve ser chamada uma vez por hora: a hora certa chega em momentos diferentes para cada fuso.
 */
public interface EnviarRelatorioMensalUseCase {

    void enviar();
}
