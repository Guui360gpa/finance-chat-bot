package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.CategoriaComPalavras;
import br.com.guilherme.financebot.application.port.in.ListarCategoriasUseCase;
import br.com.guilherme.financebot.application.port.out.CategoriaRepository;
import br.com.guilherme.financebot.application.port.out.RegraCategoriaRepository;
import br.com.guilherme.financebot.domain.valueobject.RegraCategoria;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Junta as categorias do usuário com as regras aprendidas.
 * São duas consultas no total, e não uma por categoria (o problema "N+1").
 */
public class ListarCategoriasService implements ListarCategoriasUseCase {

    private final CategoriaRepository categorias;
    private final RegraCategoriaRepository regras;

    public ListarCategoriasService(CategoriaRepository categorias, RegraCategoriaRepository regras) {
        this.categorias = Objects.requireNonNull(categorias, "categorias não pode ser nulo");
        this.regras = Objects.requireNonNull(regras, "regras não pode ser nulo");
    }

    @Override
    public List<CategoriaComPalavras> listar(Usuario usuario) {
        Objects.requireNonNull(usuario, "usuario não pode ser nulo");

        Map<Long, List<String>> palavrasPorCategoria = regras.listarPorUsuario(usuario.getId()).stream()
                .collect(Collectors.groupingBy(regra -> regra.categoria().getId(),
                        Collectors.mapping(RegraCategoria::palavraChave, Collectors.toList())));

        return categorias.listarPorUsuario(usuario.getId()).stream()
                .map(categoria -> new CategoriaComPalavras(categoria,
                        palavrasPorCategoria.getOrDefault(categoria.getId(), List.of()).stream().sorted().toList()))
                .toList();
    }
}
