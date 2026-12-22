package br.com.guilherme.financebot.application.categorizacao;

import br.com.guilherme.financebot.application.port.out.CategoriaRepository;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.CategoriaPadrao;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Categoriza por um dicionário embutido, igual para todos (mercado, uber, farmácia...).
 *
 * O dicionário só conhece nomes de categoria. A Categoria devolvida é a do próprio usuário e, se
 * ele não tiver uma com aquele nome, o resultado é vazio.
 */
public class DicionarioPadraoStrategy implements CategorizadorStrategy {

    private static final Map<CategoriaPadrao, List<String>> PALAVRAS_POR_CATEGORIA = Map.of(
            CategoriaPadrao.ALIMENTACAO, List.of("mercado", "supermercado", "feira", "açougue", "hortifruti", "restaurante",
                    "lanchonete", "lanche", "almoço", "jantar", "pizza", "café", "ifood", "uber eats"),
            CategoriaPadrao.TRANSPORTE, List.of("uber", "táxi", "ônibus", "metrô", "gasolina", "etanol", "combustível",
                    "estacionamento", "pedágio"),
            CategoriaPadrao.MORADIA, List.of("aluguel", "condomínio", "iptu", "internet", "conta de luz", "conta de água",
                    "conta de gás"),
            CategoriaPadrao.SAUDE, List.of("farmácia", "remédio", "remédios", "médico", "dentista", "consulta", "exame",
                    "plano de saúde"),
            CategoriaPadrao.LAZER, List.of("cinema", "show", "teatro", "netflix", "spotify"),
            CategoriaPadrao.SALARIO, List.of("salário"));

    /** Da expressão mais longa para a mais curta: "uber eats" é testada antes de "uber". */
    private static final List<Entrada> ENTRADAS = PALAVRAS_POR_CATEGORIA.entrySet().stream()
            .flatMap(e -> e.getValue().stream()
                    .map(palavra -> new Entrada(TextoNormalizado.de(palavra), e.getKey().nome())))
            // O desempate alfabético mantém o resultado estável: Map.of não garante ordem.
            .sorted(Comparator.comparingInt((Entrada e) -> e.expressao().tamanho()).reversed()
                    .thenComparing(e -> e.expressao().valor()))
            .toList();

    private final CategoriaRepository categorias;

    public DicionarioPadraoStrategy(CategoriaRepository categorias) {
        this.categorias = Objects.requireNonNull(categorias, "categorias não pode ser nulo");
    }

    @Override
    public Optional<Categoria> categorizar(Long usuarioId, String descricao) {
        TextoNormalizado texto = TextoNormalizado.de(descricao);
        return ENTRADAS.stream()
                .filter(entrada -> texto.contem(entrada.expressao()))
                .findFirst()
                .flatMap(entrada -> categorias.buscarPorNome(usuarioId, entrada.nomeDaCategoria()));
    }

    private record Entrada(TextoNormalizado expressao, String nomeDaCategoria) {
    }
}
