package br.com.guilherme.financebot.application.port.in;

/** Porta de entrada: o que o canal (Telegram) chama quando o usuário escolhe uma categoria. */
public interface EscolherCategoriaUseCase {

    void escolher(EscolhaDeCategoria escolha);
}
