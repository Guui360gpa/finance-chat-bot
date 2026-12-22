package br.com.guilherme.financebot.testsupport;

import br.com.guilherme.financebot.application.port.out.RegraCategoriaRepository;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.RegraCategoria;

import java.util.ArrayList;
import java.util.List;

/** Fake de RegraCategoriaRepository: guarda em memória, na ordem em que as regras foram criadas. */
public class RegraCategoriaRepositoryEmMemoria implements RegraCategoriaRepository {

    private final List<RegraCategoria> regras = new ArrayList<>();

    /** Prepara o cenário do teste. */
    public void adicionar(String palavraChave, Categoria categoria) {
        salvar(new RegraCategoria(palavraChave, categoria));
    }

    @Override
    public void salvar(RegraCategoria regra) {
        regras.removeIf(r -> r.palavraChave().equals(regra.palavraChave())
                && r.categoria().getUsuarioId().equals(regra.categoria().getUsuarioId()));
        regras.add(regra);
    }

    @Override
    public List<RegraCategoria> listarPorUsuario(Long usuarioId) {
        return regras.stream()
                .filter(r -> r.categoria().getUsuarioId().equals(usuarioId))
                .toList();
    }
}
