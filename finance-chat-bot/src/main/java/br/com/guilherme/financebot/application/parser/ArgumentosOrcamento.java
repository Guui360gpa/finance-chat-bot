package br.com.guilherme.financebot.application.parser;

import br.com.guilherme.financebot.domain.valueobject.Dinheiro;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O que vem depois de /orcamento: "alimentação 800" vira a categoria "alimentação" e R$ 800,00.
 * O valor é sempre a última parte, então o nome da categoria pode ter mais de uma palavra.
 */
public record ArgumentosOrcamento(String categoria, Dinheiro limite) {

    private static final Pattern FORMATO = Pattern.compile(
            "(\\S.*?)\\s+(?:R\\$\\s*)?(\\d[\\d.,]*)", Pattern.CASE_INSENSITIVE);

    /** Vazio se faltar a categoria ou o valor, ou se o valor for inválido ou zero. */
    public static Optional<ArgumentosOrcamento> interpretar(String argumentos) {
        Matcher partes = FORMATO.matcher(argumentos.strip());
        if (!partes.matches()) {
            return Optional.empty();
        }
        try {
            Dinheiro limite = Dinheiro.deTextoBr(partes.group(2));
            return limite.ehPositivo()
                    ? Optional.of(new ArgumentosOrcamento(partes.group(1), limite)) : Optional.empty();
        } catch (IllegalArgumentException e) {
            return Optional.empty(); // por exemplo "800.5", que não é um valor no formato brasileiro
        }
    }
}
