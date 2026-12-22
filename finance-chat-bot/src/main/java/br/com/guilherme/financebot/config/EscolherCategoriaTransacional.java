package br.com.guilherme.financebot.config;

import br.com.guilherme.financebot.application.port.in.EscolhaDeCategoria;
import br.com.guilherme.financebot.application.port.in.EscolherCategoriaUseCase;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * Fronteira de transação da escolha de categoria: o update_id, a transação atualizada e a regra
 * aprendida são gravados juntos, ou nada é gravado.
 */
@Transactional
public class EscolherCategoriaTransacional implements EscolherCategoriaUseCase {

    private final EscolherCategoriaUseCase delegado;

    public EscolherCategoriaTransacional(EscolherCategoriaUseCase delegado) {
        this.delegado = Objects.requireNonNull(delegado, "delegado não pode ser nulo");
    }

    @Override
    public void escolher(EscolhaDeCategoria escolha) {
        delegado.escolher(escolha);
    }
}
