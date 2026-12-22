package br.com.guilherme.financebot.application.categorizacao;

import br.com.guilherme.financebot.application.port.out.RegraCategoriaRepository;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.RegraCategoria;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

/** Categoriza pelas regras que o bot aprendeu com as correções do próprio usuário. */
public class RegraDoUsuarioStrategy implements CategorizadorStrategy {

    /** A mais longa ganha ("bar do zé" antes de "bar"); o desempate alfabético deixa o resultado estável. */
    private static final Comparator<RegraCategoria> MAIS_ESPECIFICA_PRIMEIRO =
            Comparator.comparingInt((RegraCategoria r) -> TextoNormalizado.de(r.palavraChave()).tamanho()).reversed()
                    .thenComparing(RegraCategoria::palavraChave);

    private final RegraCategoriaRepository regras;

    public RegraDoUsuarioStrategy(RegraCategoriaRepository regras) {
        this.regras = Objects.requireNonNull(regras, "regras não pode ser nulo");
    }

    @Override
    public Optional<Categoria> categorizar(Long usuarioId, String descricao) {
        TextoNormalizado texto = TextoNormalizado.de(descricao);
        return regras.listarPorUsuario(usuarioId).stream()
                .filter(regra -> texto.contem(TextoNormalizado.de(regra.palavraChave())))
                .min(MAIS_ESPECIFICA_PRIMEIRO)
                .map(RegraCategoria::categoria);
    }
}
