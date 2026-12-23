package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.categorizacao.TextoNormalizado;
import br.com.guilherme.financebot.application.port.in.DefinirOrcamentoComando;
import br.com.guilherme.financebot.application.port.in.DefinirOrcamentoUseCase;
import br.com.guilherme.financebot.application.port.in.ResultadoOrcamento;
import br.com.guilherme.financebot.application.port.out.AlertaEnviadoRepository;
import br.com.guilherme.financebot.application.port.out.CategoriaRepository;
import br.com.guilherme.financebot.application.port.out.OrcamentoRepository;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Caso de uso: cria o orçamento da categoria ou altera o limite do que já existe.
 *
 * Com um limite novo, os alertas já enviados deixam de valer: 80% de R$ 1.000 é outro aviso, diferente
 * dos 80% de R$ 100.
 */
public class DefinirOrcamentoService implements DefinirOrcamentoUseCase {

    private final CategoriaRepository categorias;
    private final OrcamentoRepository orcamentos;
    private final AlertaEnviadoRepository alertas;

    public DefinirOrcamentoService(CategoriaRepository categorias, OrcamentoRepository orcamentos,
                                   AlertaEnviadoRepository alertas) {
        this.categorias = Objects.requireNonNull(categorias, "categorias não pode ser nulo");
        this.orcamentos = Objects.requireNonNull(orcamentos, "orcamentos não pode ser nulo");
        this.alertas = Objects.requireNonNull(alertas, "alertas não pode ser nulo");
    }

    @Override
    public ResultadoOrcamento definir(DefinirOrcamentoComando comando) {
        Objects.requireNonNull(comando, "comando não pode ser nulo");

        // Procura só entre as categorias do próprio usuário. "alimentacao" encontra "Alimentação".
        List<Categoria> doUsuario = categorias.listarPorUsuario(comando.usuario().getId());
        TextoNormalizado procurado = TextoNormalizado.de(comando.nomeDaCategoria());
        return doUsuario.stream()
                .filter(categoria -> TextoNormalizado.de(categoria.getNome()).equals(procurado))
                .findFirst()
                .<ResultadoOrcamento>map(categoria -> salvar(categoria, comando.limite()))
                .orElseGet(() -> new ResultadoOrcamento.CategoriaDesconhecida(doUsuario));
    }

    private ResultadoOrcamento salvar(Categoria categoria, Dinheiro limite) {
        Optional<Orcamento> existente = orcamentos.buscarPorCategoria(categoria.getUsuarioId(), categoria.getId());
        Optional<Dinheiro> anterior = existente.map(Orcamento::getLimite);

        if (existente.isPresent()) {
            existente.get().alterarLimite(limite);
            orcamentos.salvar(existente.get());
            if (!anterior.get().equals(limite)) {
                alertas.esquecer(existente.get().getId());
            }
        } else {
            orcamentos.salvar(Orcamento.novo(categoria.getUsuarioId(), categoria.getId(), limite));
        }
        return new ResultadoOrcamento.Definido(categoria, limite, anterior);
    }
}
