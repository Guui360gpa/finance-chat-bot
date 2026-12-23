package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.VerificarOrcamentoUseCase;
import br.com.guilherme.financebot.application.port.out.AlertaEnviadoRepository;
import br.com.guilherme.financebot.application.port.out.NotificacaoFalhouException;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.NivelAlerta;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.util.Objects;

/**
 * Caso de uso: avisa quando os gastos do mês chegam a 80% ou a 100% do orçamento da categoria.
 *
 * Cada nível é avisado uma vez só por mês. O alerta só é registrado DEPOIS de entregue: se o Telegram
 * estiver fora do ar, o próximo gasto tenta de novo.
 */
public class VerificarOrcamentoService implements VerificarOrcamentoUseCase {

    private static final System.Logger LOG = System.getLogger(VerificarOrcamentoService.class.getName());

    private final ConsultarImpactoNoOrcamento consultarImpacto;
    private final AlertaEnviadoRepository alertas;
    private final NotificadorPort notificador;

    public VerificarOrcamentoService(ConsultarImpactoNoOrcamento consultarImpacto, AlertaEnviadoRepository alertas,
                                     NotificadorPort notificador) {
        this.consultarImpacto = Objects.requireNonNull(consultarImpacto, "consultarImpacto não pode ser nulo");
        this.alertas = Objects.requireNonNull(alertas, "alertas não pode ser nulo");
        this.notificador = Objects.requireNonNull(notificador, "notificador não pode ser nulo");
    }

    @Override
    public void verificar(Usuario usuario, Transacao transacao) {
        consultarImpacto.consultar(usuario, transacao).ifPresent(impacto ->
                impacto.consumo().nivelAlcancado().ifPresent(nivel -> alertar(usuario, impacto, nivel)));
    }

    private void alertar(Usuario usuario, ImpactoNoOrcamento impacto, NivelAlerta nivel) {
        Long orcamentoId = impacto.orcamento().getId();
        if (alertas.foiEnviado(orcamentoId, impacto.mes(), nivel)) {
            return;
        }
        if (notificar(usuario, Respostas.alertaOrcamento(impacto, nivel))) {
            // Marca também os níveis abaixo: quem já soube dos 100% não precisa ouvir depois sobre os 80%.
            nivel.ateAqui().forEach(ateEste -> alertas.registrar(orcamentoId, impacto.mes(), ateEste));
        }
    }

    /** Diz se a mensagem foi entregue. */
    private boolean notificar(Usuario usuario, String mensagem) {
        try {
            notificador.notificar(usuario, mensagem);
            return true;
        } catch (NotificacaoFalhouException e) {
            LOG.log(System.Logger.Level.WARNING,
                    "Não foi possível notificar o usuário " + usuario.getId() + ": " + e.getMessage());
            return false;
        }
    }
}
