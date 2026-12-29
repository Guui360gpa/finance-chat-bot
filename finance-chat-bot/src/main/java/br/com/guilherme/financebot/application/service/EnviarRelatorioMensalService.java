package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.EnviarRelatorioMensalUseCase;
import br.com.guilherme.financebot.application.port.in.GerarResumoUseCase;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.application.port.out.UsuarioRepository;
import br.com.guilherme.financebot.domain.model.ResumoMensal;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.time.Clock;
import java.time.YearMonth;
import java.util.Objects;

/**
 * Gera e envia o relatório do mês anterior de cada usuário. Não sabe que dia é nem quando deve rodar:
 * quem decide isso é o agendamento.
 *
 * Um usuário não atrapalha o outro: se o envio de um falhar (por exemplo, porque ele bloqueou o bot),
 * a falha vira log e o próximo é atendido. Também por isso não há uma transação em volta de tudo.
 */
public class EnviarRelatorioMensalService implements EnviarRelatorioMensalUseCase {

    private static final System.Logger LOG = System.getLogger(EnviarRelatorioMensalService.class.getName());

    private final UsuarioRepository usuarios;
    private final GerarResumoUseCase gerarResumo;
    private final NotificadorPort notificador;
    private final Clock clock;

    public EnviarRelatorioMensalService(UsuarioRepository usuarios, GerarResumoUseCase gerarResumo,
                                        NotificadorPort notificador, Clock clock) {
        this.usuarios = Objects.requireNonNull(usuarios, "usuarios não pode ser nulo");
        this.gerarResumo = Objects.requireNonNull(gerarResumo, "gerarResumo não pode ser nulo");
        this.notificador = Objects.requireNonNull(notificador, "notificador não pode ser nulo");
        this.clock = Objects.requireNonNull(clock, "clock não pode ser nulo");
    }

    @Override
    public void enviar() {
        for (Usuario usuario : usuarios.listarTodos()) {
            try {
                enviarPara(usuario);
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING,
                        "Não foi possível enviar o relatório ao usuário " + usuario.getId() + ": " + e.getMessage());
            }
        }
    }

    private void enviarPara(Usuario usuario) {
        YearMonth mesAtual = YearMonth.from(clock.instant().atZone(usuario.getFusoHorario()));
        ResumoMensal resumo = gerarResumo.gerar(usuario, mesAtual.minusMonths(1));
        if (resumo.estaVazio()) {
            return; // quem não usou o bot no mês não recebe uma mensagem só com zeros
        }
        notificador.notificar(usuario, Respostas.relatorioMensal(resumo));
    }
}
