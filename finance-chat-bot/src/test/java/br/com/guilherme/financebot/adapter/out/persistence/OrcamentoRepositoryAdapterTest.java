package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.Orcamento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrcamentoRepositoryAdapterTest extends RepositorioTestBase {

    @Autowired
    private OrcamentoRepositoryAdapter orcamentos;

    private Long guilherme;
    private Long lazer;

    @BeforeEach
    void criarUsuarioECategoria() {
        guilherme = novoUsuario(1);
        lazer = novaCategoria(guilherme, "Lazer").getId();
    }

    @Test
    void guardaOLimiteComOsCentavos() {
        Orcamento salvo = orcamentos.salvar(Orcamento.novo(guilherme, lazer, Dinheiro.de("250.90")));
        irAoBanco();

        assertThat(orcamentos.buscarPorCategoria(guilherme, lazer)).get()
                .usingRecursiveComparison().isEqualTo(salvo);
        assertThat(salvo.getLimite()).isEqualTo(Dinheiro.de("250.90"));
    }

    @Test
    void mudarOLimiteAlteraAMesmaLinha() {
        orcamentos.salvar(Orcamento.novo(guilherme, lazer, Dinheiro.de("250.00")));
        irAoBanco();

        Orcamento orcamento = orcamentos.buscarPorCategoria(guilherme, lazer).orElseThrow();
        orcamento.alterarLimite(Dinheiro.de("300.00"));
        orcamentos.salvar(orcamento);
        irAoBanco();

        assertThat(orcamentos.buscarPorCategoria(guilherme, lazer).orElseThrow().getLimite())
                .isEqualTo(Dinheiro.de("300.00"));
        assertThat(contar("orcamento")).isEqualTo(1);
    }

    @Test
    void listaSoOsDoUsuario() {
        Long joao = novoUsuario(2);
        Long lazerDoJoao = novaCategoria(joao, "Lazer").getId();
        orcamentos.salvar(Orcamento.novo(guilherme, lazer, Dinheiro.de("250.00")));
        orcamentos.salvar(Orcamento.novo(joao, lazerDoJoao, Dinheiro.de("900.00")));
        irAoBanco();

        assertThat(orcamentos.listarPorUsuario(guilherme))
                .extracting(Orcamento::getCategoriaId).containsExactly(lazer);
        assertThat(orcamentos.buscarPorCategoria(guilherme, lazerDoJoao)).isEmpty();
    }

    @Test
    void oBancoRecusaDoisOrcamentosParaAMesmaCategoria() {
        orcamentos.salvar(Orcamento.novo(guilherme, lazer, Dinheiro.de("250.00")));

        assertThatThrownBy(() -> orcamentos.salvar(Orcamento.novo(guilherme, lazer, Dinheiro.de("300.00"))))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
