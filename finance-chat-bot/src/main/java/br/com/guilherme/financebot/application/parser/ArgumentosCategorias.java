package br.com.guilherme.financebot.application.parser;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que vem depois de /categorias: "nova Pets" pede para criar a categoria "Pets". */
public final class ArgumentosCategorias {

    private static final Pattern NOVA = Pattern.compile(
            "nova(?:\\s+(.*))?", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private ArgumentosCategorias() {
    }

    /** O nome pedido, que é "" se a pessoa mandou só "nova". Vazio se não é um pedido para criar. */
    public static Optional<String> nomeDaNova(String argumentos) {
        Matcher partes = NOVA.matcher(argumentos.strip());
        if (!partes.matches()) {
            return Optional.empty();
        }
        return Optional.of(partes.group(1) == null ? "" : partes.group(1));
    }
}
