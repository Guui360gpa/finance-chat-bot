package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.categorizacao.TextoNormalizado;
import br.com.guilherme.financebot.application.port.in.CriarCategoriaUseCase;
import br.com.guilherme.financebot.application.port.in.ResultadoNovaCategoria;
import br.com.guilherme.financebot.application.port.out.CategoriaRepository;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.util.Objects;

/**
 * Caso de uso: cria uma categoria do usuário.
 *
 * A UNIQUE do banco só recusa o nome idêntico. Aqui a comparação ignora maiúsculas e acentos, como no
 * /orcamento: com "Saúde" e "saude" ao mesmo tempo, o /orcamento não saberia qual das duas é a certa.
 */
public class CriarCategoriaService implements CriarCategoriaUseCase {

    private final CategoriaRepository categorias;

    public CriarCategoriaService(CategoriaRepository categorias) {
        this.categorias = Objects.requireNonNull(categorias, "categorias não pode ser nulo");
    }

    @Override
    public ResultadoNovaCategoria criar(Usuario usuario, String nome) {
        Objects.requireNonNull(usuario, "usuario não pode ser nulo");
        Objects.requireNonNull(nome, "nome não pode ser nulo");

        String limpo = nome.strip().replaceAll("\\s+", " "); // uma quebra de linha bagunçaria o /categorias
        TextoNormalizado procurado = TextoNormalizado.de(limpo);
        if (procurado.valor().isEmpty()) {
            return new ResultadoNovaCategoria.NomeVazio();
        }
        if (limpo.length() > Categoria.NOME_MAX) {
            return new ResultadoNovaCategoria.NomeLongoDemais(Categoria.NOME_MAX);
        }
        return categorias.listarPorUsuario(usuario.getId()).stream()
                .filter(categoria -> TextoNormalizado.de(categoria.getNome()).equals(procurado))
                .findFirst()
                .<ResultadoNovaCategoria>map(ResultadoNovaCategoria.JaExiste::new)
                .orElseGet(() -> new ResultadoNovaCategoria.Criada(
                        categorias.salvar(Categoria.nova(usuario.getId(), limpo))));
    }
}
