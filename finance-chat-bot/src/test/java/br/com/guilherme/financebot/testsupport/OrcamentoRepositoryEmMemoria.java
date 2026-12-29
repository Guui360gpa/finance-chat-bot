package br.com.guilherme.financebot.testsupport;

import br.com.guilherme.financebot.application.port.out.OrcamentoRepository;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Fake de OrcamentoRepository: guarda em memória e atribui ids como o banco faria. */
public class OrcamentoRepositoryEmMemoria implements OrcamentoRepository {

    private final List<Orcamento> orcamentos = new ArrayList<>();
    private long proximoId = 1;

    @Override
    public Optional<Orcamento> buscarPorCategoria(Long usuarioId, Long categoriaId) {
        return orcamentos.stream()
                .filter(o -> o.getUsuarioId().equals(usuarioId) && o.getCategoriaId().equals(categoriaId))
                .findFirst()
                .map(o -> copiar(o.getId(), o)); // como o banco: mudar o objeto lido não muda o que está gravado
    }

    @Override
    public List<Orcamento> listarPorUsuario(Long usuarioId) {
        return orcamentos.stream()
                .filter(o -> o.getUsuarioId().equals(usuarioId))
                .map(o -> copiar(o.getId(), o))
                .toList();
    }

    @Override
    public Orcamento salvar(Orcamento orcamento) {
        Orcamento salvo = copiar(orcamento.getId() == null ? proximoId++ : orcamento.getId(), orcamento);
        orcamentos.removeIf(o -> o.getId().equals(salvo.getId()));
        orcamentos.add(salvo);
        return salvo;
    }

    public List<Orcamento> todos() {
        return List.copyOf(orcamentos);
    }

    private static Orcamento copiar(Long id, Orcamento o) {
        return Orcamento.reconstruir(id, o.getUsuarioId(), o.getCategoriaId(), o.getLimite());
    }
}
