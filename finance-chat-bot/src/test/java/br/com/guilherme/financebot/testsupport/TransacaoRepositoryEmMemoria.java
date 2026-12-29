package br.com.guilherme.financebot.testsupport;


import br.com.guilherme.financebot.application.port.out.TransacaoRepository;
import br.com.guilherme.financebot.domain.model.Transacao;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Fake de TransacaoRepository: guarda em memória, atribui ids às novas e troca as já salvas, como o banco. */
public class TransacaoRepositoryEmMemoria implements TransacaoRepository {

    private final List<Transacao> salvas = new ArrayList<>();
    private final AtomicLong sequencia = new AtomicLong();

    @Override
    public Transacao salvar(Transacao t) {
        Long id = t.getId() == null ? sequencia.incrementAndGet() : t.getId();
        Transacao salva = Transacao.reconstituir(id, t.getUsuarioId(), t.getCategoriaId(),
                t.getTipo(), t.getValor(), t.getDescricao(), t.getOcorridaEm(), t.getMensagemOriginal(),
                t.getDesfeitaEm(), t.getCriadaEm());
        salvas.removeIf(existente -> existente.getId().equals(id));
        salvas.add(salva);
        return salva;
    }

    /** Devolve uma cópia: como no banco, mudar o objeto não vale nada sem chamar salvar. */
    @Override
    public Optional<Transacao> buscarPorId(Long usuarioId, Long transacaoId) {
        return salvas.stream()
                .filter(t -> t.getId().equals(transacaoId) && t.getUsuarioId().equals(usuarioId))
                .map(t -> Transacao.reconstituir(t.getId(), t.getUsuarioId(), t.getCategoriaId(), t.getTipo(),
                        t.getValor(), t.getDescricao(), t.getOcorridaEm(), t.getMensagemOriginal(),
                        t.getDesfeitaEm(), t.getCriadaEm()))
                .findFirst();
    }

    @Override
    public Optional<Transacao> buscarUltimaRegistrada(Long usuarioId) {
        return salvas.stream()
                .filter(t -> t.getUsuarioId().equals(usuarioId) && !t.ehDesfeita())
                .max(Comparator.comparing(Transacao::getId))
                .flatMap(t -> buscarPorId(usuarioId, t.getId()));
    }

    /** Mesma semântica do banco: intervalo [inicio, fim), ordenado por ocorridaEm, desfeitas incluídas. */
    @Override
    public List<Transacao> listarNoPeriodo(Long usuarioId, Instant inicio, Instant fim) {
        return salvas.stream()
                .filter(t -> t.getUsuarioId().equals(usuarioId))
                .filter(t -> !t.getOcorridaEm().isBefore(inicio) && t.getOcorridaEm().isBefore(fim))
                .sorted(Comparator.comparing(Transacao::getOcorridaEm))
                .toList();
    }

    public List<Transacao> todas() {
        return List.copyOf(salvas);
    }
}
