package br.com.guilherme.financebot.application.port.in;

/**
 * Porta de entrada: manda o relatório do mês que acabou a quem já deveria ter recebido e ainda não recebeu.
 * Deve ser chamada de tempos em tempos, porque a hora certa chega em momentos diferentes para cada fuso.
 * Chamar mais vezes do que o necessário não repete o relatório.
 */
public interface EnviarRelatorioMensalUseCase {

    void enviar();
}
