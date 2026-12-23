package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.DesfazerUltimaTransacaoUseCase;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.application.port.out.TransacaoRepository;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;

/**
 * Caso de uso: desfaz a última transação registrada.
 *
 * É um soft delete: a linha continua no banco, com a data em que foi desfeita, e só deixa de contar
 * nas somas. Chamar de novo desfaz a anterior, porque a busca pula as que já foram desfeitas.
 */
public class DesfazerUltimaTransacaoService implements DesfazerUltimaTransacaoUseCase {

    private final TransacaoRepository transacoes;
    private final ConsultarImpactoNoOrcamento consultarImpacto;
    private final NotificadorPort notificador;
    private final Clock clock;

    public DesfazerUltimaTransacaoService(TransacaoRepository transacoes, ConsultarImpactoNoOrcamento consultarImpacto,
                                          NotificadorPort notificador, Clock clock) {
        this.transacoes = Objects.requireNonNull(transacoes, "transacoes não pode ser nulo");
        this.consultarImpacto = Objects.requireNonNull(consultarImpacto, "consultarImpacto não pode ser nulo");
        this.notificador = Objects.requireNonNull(notificador, "notificador não pode ser nulo");
        this.clock = Objects.requireNonNull(clock, "clock não pode ser nulo");
    }

    @Override
    public void desfazer(Usuario usuario) {
        Objects.requireNonNull(usuario, "usuario não pode ser nulo");

        Optional<Transacao> ultima = transacoes.buscarUltimaRegistrada(usuario.getId());
        if (ultima.isEmpty()) {
            notificador.notificar(usuario, Respostas.NADA_PARA_DESFAZER);
            return;
        }

        ultima.get().desfazer(clock.instant());
        Transacao desfeita = transacoes.salvar(ultima.get());
        notificador.notificar(usuario, Respostas.transacaoDesfeita(desfeita, usuario.getFusoHorario())
                + consultarImpacto.consultar(usuario, desfeita)
                        .map(impacto -> "\n\n" + Respostas.impactoNoOrcamento(impacto)).orElse(""));
    }
}
