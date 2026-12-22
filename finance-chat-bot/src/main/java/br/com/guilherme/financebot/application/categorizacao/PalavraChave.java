package br.com.guilherme.financebot.application.categorizacao;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Descobre o que vale a pena lembrar de uma descrição: "padaria do zé" ensina "padaria".
 *
 * Corta no primeiro conectivo que indica QUAL (do, da, no, com...). O "de" não corta, porque
 * costuma dizer QUE TIPO: "conta de celular" não pode virar uma regra para toda "conta".
 */
public final class PalavraChave {

    /** Tamanho da coluna regra_categoria.palavra_chave. */
    static final int TAMANHO_MAXIMO = 60;

    private static final Set<String> CONECTIVOS = Set.of("do", "da", "dos", "das", "no", "na", "nos", "nas",
            "em", "num", "numa", "com", "pro", "pra", "para");

    private PalavraChave() {
    }

    /** Já normalizada (minúscula e sem acentos). Vazia se a descrição não tiver nenhuma palavra. */
    public static Optional<String> extrair(String descricao) {
        List<String> palavras = Arrays.stream(TextoNormalizado.de(descricao).valor().split(" "))
                .filter(palavra -> !palavra.isEmpty())
                .toList();
        if (palavras.isEmpty()) {
            return Optional.empty();
        }

        StringBuilder chave = new StringBuilder(palavras.getFirst());
        for (String palavra : palavras.subList(1, palavras.size())) {
            if (CONECTIVOS.contains(palavra) || chave.length() + 1 + palavra.length() > TAMANHO_MAXIMO) {
                break;
            }
            chave.append(' ').append(palavra);
        }
        // Uma primeira palavra maior que a coluna não vira regra: cortada, ela nunca casaria.
        return chave.length() > TAMANHO_MAXIMO ? Optional.empty() : Optional.of(chave.toString());
    }
}
