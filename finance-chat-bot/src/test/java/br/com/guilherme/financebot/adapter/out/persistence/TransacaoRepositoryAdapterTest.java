package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.TipoTransacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TransacaoRepositoryAdapterTest extends RepositorioTestBase {

    private static final Instant INICIO = Instant.parse("2026-03-01T03:00:00Z");
    private static final Instant FIM = Instant.parse("2026-04-01T03:00:00Z");

    @Autowired
    private TransacaoRepositoryAdapter transacoes;

    private Long guilherme;
    private Long joao;

    @BeforeEach
    void criarUsuarios() {
        guilherme = novoUsuario(1);
        joao = novoUsuario(2);
    }

    private Transacao gasto(Long usuarioId, String descricao, Instant ocorridaEm) {
        return transacoes.salvar(Transacao.registrar(usuarioId, TipoTransacao.DESPESA, Dinheiro.de("45.90"),
                descricao, ocorridaEm, "gastei 45,90 " + descricao, AGORA));
    }

    @Test
    void devolveATransacaoComoFoiSalva() {
        Transacao nova = Transacao.registrar(guilherme, TipoTransacao.RECEITA, Dinheiro.de("5200.55"), "salário",
                INICIO, "recebi 5200,55 salário", AGORA);
        nova.categorizar(novaCategoria(guilherme, "Salário").getId());
        Transacao salva = transacoes.salvar(nova);
        irAoBanco();

        assertThat(transacoes.buscarPorId(guilherme, salva.getId())).get()
                .usingRecursiveComparison().isEqualTo(salva);
        assertThat(salva).usingRecursiveComparison().ignoringFields("id").isEqualTo(nova);
    }

    @Test
    void aceitaTransacaoSemCategoriaESemDescricao() {
        Transacao salva = gasto(guilherme, null, AGORA);
        irAoBanco();

        Transacao lida = transacoes.buscarPorId(guilherme, salva.getId()).orElseThrow();
        assertThat(lida.getCategoriaId()).isNull();
        assertThat(lida.getDescricao()).isNull();
    }

    /** O limite do domínio e o da coluna NUMERIC(12,2) precisam ser o mesmo. */
    @Test
    void oMaiorValorDoDominioCabeNaColuna() {
        Transacao salva = transacoes.salvar(Transacao.registrar(guilherme, TipoTransacao.DESPESA,
                Transacao.VALOR_MAXIMO, "iate", AGORA, "gastei muito", AGORA));
        irAoBanco();

        assertThat(transacoes.buscarPorId(guilherme, salva.getId()).orElseThrow().getValor())
                .isEqualTo(Transacao.VALOR_MAXIMO);
    }

    @Test
    void desfazerAlteraAMesmaLinhaSemApagar() {
        Long id = gasto(guilherme, "mercado", AGORA).getId();
        irAoBanco();

        Transacao transacao = transacoes.buscarPorId(guilherme, id).orElseThrow();
        transacao.desfazer(AGORA.plusSeconds(60));
        transacoes.salvar(transacao);
        irAoBanco();

        assertThat(transacoes.buscarPorId(guilherme, id).orElseThrow().getDesfeitaEm())
                .isEqualTo(AGORA.plusSeconds(60));
        assertThat(contar("transacao")).isEqualTo(1);
    }

    @Test
    void umUsuarioNaoEncontraATransacaoDoOutro() {
        Long doJoao = gasto(joao, "uber", AGORA).getId();
        irAoBanco();

        assertThat(transacoes.buscarPorId(guilherme, doJoao)).isEmpty();
    }

    @Test
    void oPeriodoIncluiOInicioEDeixaOFimDeFora() {
        gasto(guilherme, "antes", INICIO.minusMillis(1));
        gasto(guilherme, "no início", INICIO);
        gasto(guilherme, "no último instante", FIM.minusMillis(1));
        gasto(guilherme, "no fim", FIM);
        irAoBanco();

        assertThat(transacoes.listarNoPeriodo(guilherme, INICIO, FIM))
                .extracting(Transacao::getDescricao).containsExactly("no início", "no último instante");
    }

    @Test
    void oPeriodoVemEmOrdemDeDataESoComAsDoUsuario() {
        gasto(guilherme, "dia 20", Instant.parse("2026-03-20T12:00:00Z"));
        gasto(joao, "do João", Instant.parse("2026-03-10T12:00:00Z"));
        gasto(guilherme, "dia 5", Instant.parse("2026-03-05T12:00:00Z"));
        irAoBanco();
        // O índice da tabela já devolve em ordem de data, mesmo sem o ORDER BY. Sem ele, o teste vê a diferença.
        jdbc.execute("SET LOCAL enable_indexscan = off");

        assertThat(transacoes.listarNoPeriodo(guilherme, INICIO, FIM))
                .extracting(Transacao::getDescricao).containsExactly("dia 5", "dia 20");
    }

    /** Ignorar as desfeitas nas contas é regra do domínio (Extrato), e não da consulta. */
    @Test
    void oPeriodoTrazTambemAsDesfeitas() {
        Transacao desfeita = gasto(guilherme, "mercado", AGORA);
        desfeita.desfazer(AGORA);
        transacoes.salvar(desfeita);
        irAoBanco();

        assertThat(transacoes.listarNoPeriodo(guilherme, INICIO, FIM))
                .singleElement().matches(Transacao::ehDesfeita);
    }

    @Test
    void aUltimaRegistradaNaoEAMaisRecentePorData() {
        gasto(guilherme, "hoje", AGORA);
        gasto(guilherme, "ontem", AGORA.minusSeconds(86_400));
        gasto(joao, "do João", AGORA);
        irAoBanco();

        assertThat(transacoes.buscarUltimaRegistrada(guilherme).orElseThrow().getDescricao()).isEqualTo("ontem");
    }

    @Test
    void aUltimaRegistradaPulaAsDesfeitas() {
        gasto(guilherme, "primeira", AGORA);
        Transacao segunda = gasto(guilherme, "segunda", AGORA);
        segunda.desfazer(AGORA);
        transacoes.salvar(segunda);
        irAoBanco();

        assertThat(transacoes.buscarUltimaRegistrada(guilherme).orElseThrow().getDescricao()).isEqualTo("primeira");
    }

    @Test
    void semTransacoesNaoHaUltimaRegistrada() {
        assertThat(transacoes.buscarUltimaRegistrada(guilherme)).isEmpty();
    }
}
