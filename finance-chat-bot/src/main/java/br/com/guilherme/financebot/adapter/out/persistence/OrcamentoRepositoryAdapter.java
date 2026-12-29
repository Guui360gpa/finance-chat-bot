package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.application.port.out.OrcamentoRepository;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Adapter de saída: implementa a porta OrcamentoRepository usando JPA. */
@Repository
public class OrcamentoRepositoryAdapter implements OrcamentoRepository {

    private final OrcamentoJpaRepository jpa;

    public OrcamentoRepositoryAdapter(OrcamentoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Orcamento> buscarPorCategoria(Long usuarioId, Long categoriaId) {
        return jpa.findByUsuarioIdAndCategoriaId(usuarioId, categoriaId).map(OrcamentoMapper::paraDominio);
    }

    @Override
    public List<Orcamento> listarPorUsuario(Long usuarioId) {
        return jpa.findByUsuarioId(usuarioId).stream().map(OrcamentoMapper::paraDominio).toList();
    }

    @Override
    public Orcamento salvar(Orcamento orcamento) {
        return OrcamentoMapper.paraDominio(jpa.save(OrcamentoMapper.paraEntidade(orcamento)));
    }
}
