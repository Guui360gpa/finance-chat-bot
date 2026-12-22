package br.com.guilherme.financebot.application.port.in;

import br.com.guilherme.financebot.domain.valueobject.Categoria;

import java.util.List;

/** Uma categoria e as palavras-chave que o usuário já ensinou para ela, em ordem alfabética. */
public record CategoriaComPalavras(Categoria categoria, List<String> palavras) {

    public CategoriaComPalavras {
        palavras = List.copyOf(palavras);
    }
}
