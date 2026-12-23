package br.com.guilherme.financebot.application.port.in;

import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.util.Objects;

/**
 * Dados para definir o limite mensal de uma categoria.
 *
 * @param nomeDaCategoria como o usuário escreveu, sem se preocupar com maiúsculas e acentos
 */
public record DefinirOrcamentoComando(Usuario usuario, String nomeDaCategoria, Dinheiro limite) {

    public DefinirOrcamentoComando {
        Objects.requireNonNull(usuario, "usuario não pode ser nulo");
        Objects.requireNonNull(nomeDaCategoria, "nomeDaCategoria não pode ser nulo");
        Objects.requireNonNull(limite, "limite não pode ser nulo");
    }
}
