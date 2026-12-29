package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.out.NotificacaoFalhouException;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.service.CalculadoraOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.TipoTransacao;
import br.com.guilherme.financebot.domain.valueobject.Usuario;
import br.com.guilherme.financebot.testsupport.CategoriaRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.NotificadorFalso;
import br.com.guilherme.financebot.testsupport.OrcamentoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.TransacaoRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.UsuarioRepositoryEmMemoria;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EnviarRelatorioMensalServiceTest {

    private static final String DIA_1_DE_JANEIRO = "2027-01-01T11:00:00Z"; // 08:00 em São Paulo
    private static final String DEZEMBRO = "2026-12-10T15:00:00Z";

    private final UsuarioRepositoryEmMemoria usuarios = new UsuarioRepositoryEmMemoria();
    private final TransacaoRepositoryEmMemoria transacoes = new TransacaoRepositoryEmMemoria();
    private final NotificadorFalso telegram = new NotificadorFalso();

    private final Usuario ana = usuarios.salvar(Usuario.novo(111L, "Ana", Instant.parse(DEZEMBRO)));
    private final Usuario bia = usuarios.salvar(Usuario.novo(222L, "Bia", Instant.parse(DEZEMBRO)));

    private void gasto(Usuario usuario, String valor, String quando) {
        Instant momento = Instant.parse(quando);
        transacoes.salvar(Transacao.registrar(usuario.getId(), TipoTransacao.DESPESA, Dinheiro.de(valor),
                "x", momento, "m", momento));
    }

    private void enviar(NotificadorFalso canal) {
        var gerarResumo = new GerarResumoService(transacoes, new CategoriaRepositoryEmMemoria(),
                new OrcamentoRepositoryEmMemoria(), new CalculadoraOrcamento());
        new EnviarRelatorioMensalService(usuarios, gerarResumo, canal,
                Clock.fixed(Instant.parse(DIA_1_DE_JANEIRO), ZoneOffset.UTC)).enviar();
    }

    private static List<Long> destinatarios(NotificadorFalso canal) {
        return canal.enviados().stream().map(envio -> envio.destinatario().getTelegramId()).toList();
    }

    @Test
    void mandaACadaUmORelatorioDoMesAnterior() {
        gasto(ana, "30", DEZEMBRO);
        gasto(ana, "500", DIA_1_DE_JANEIRO); // já é do mês novo
        gasto(bia, "70", DEZEMBRO);

        enviar(telegram);

        assertThat(destinatarios(telegram)).containsExactly(111L, 222L);
        assertThat(telegram.enviados().get(0).mensagem()).isEqualTo("""
                Relatório de dezembro

                Receitas: R$ 0,00
                Despesas: R$ 30,00
                Saldo: -R$ 30,00

                Gastos por categoria:
                - Sem categoria: R$ 30,00""");
        assertThat(telegram.enviados().get(1).mensagem()).contains("Despesas: R$ 70,00");
    }

    @Test
    void quemNaoRegistrouNadaNoMesNaoRecebe() {
        gasto(ana, "500", DIA_1_DE_JANEIRO);
        gasto(bia, "70", DEZEMBRO);

        enviar(telegram);

        assertThat(destinatarios(telegram)).containsExactly(222L);
    }

    @Test
    void aFalhaDeUmNaoImpedeOEnvioDosOutros() {
        gasto(ana, "30", DEZEMBRO);
        gasto(bia, "70", DEZEMBRO);
        var anaBloqueouOBot = new NotificadorFalso() {
            @Override
            public void notificar(Usuario destinatario, String mensagem) {
                if (destinatario.getTelegramId() == 111L) {
                    throw new NotificacaoFalhouException("bloqueado");
                }
                super.notificar(destinatario, mensagem);
            }
        };

        enviar(anaBloqueouOBot);

        assertThat(destinatarios(anaBloqueouOBot)).containsExactly(222L);
    }
}
