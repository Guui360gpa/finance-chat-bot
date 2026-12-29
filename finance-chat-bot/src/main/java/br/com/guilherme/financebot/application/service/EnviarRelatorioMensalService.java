package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.EnviarRelatorioMensalUseCase;
import br.com.guilherme.financebot.application.port.in.GerarResumoUseCase;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.application.port.out.RelatorioEnviadoRepository;
import br.com.guilherme.financebot.application.port.out.UsuarioRepository;
import br.com.guilherme.financebot.domain.model.ResumoMensal;
import br.com.guilherme.financebot.domain.service.CalendarioDoRelatorio;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Objects;

/**
 * Gera e envia o relatório do mês anterior, uma vez para cada usuário. O prazo, no fuso de cada um, é do
 * CalendarioDoRelatorio; o agendamento só chama este caso de uso de hora em hora.
 *
 * Primeiro entrega, depois marca, como nos alertas de orçamento: se o Telegram estiver fora do ar, o
 * relatório não é marcado, e a próxima hora tenta de novo. O preço é que, se o bot cair bem entre as duas
 * coisas, o relatório sai repetido. Repetir é melhor do que nunca chegar.
 *
 * Um usuário não atrapalha o outro: se o envio de um falhar (por exemplo, porque ele bloqueou o bot),
 * a falha vira log e o próximo é atendido. Também por isso não há uma transação em volta de tudo.
 */
public class EnviarRelatorioMensalService implements EnviarRelatorioMensalUseCase {

    private static final System.Logger LOG = System.getLogger(EnviarRelatorioMensalService.class.getName());

    private final UsuarioRepository usuarios;
    private final GerarResumoUseCase gerarResumo;
    private final CalendarioDoRelatorio calendario;
    private final RelatorioEnviadoRepository enviados;
    private final NotificadorPort notificador;
    private final Clock clock;

    public EnviarRelatorioMensalService(UsuarioRepository usuarios, GerarResumoUseCase gerarResumo,
                                        CalendarioDoRelatorio calendario, RelatorioEnviadoRepository enviados,
                                        NotificadorPort notificador, Clock clock) {
        this.usuarios = Objects.requireNonNull(usuarios, "usuarios não pode ser nulo");
        this.gerarResumo = Objects.requireNonNull(gerarResumo, "gerarResumo não pode ser nulo");
        this.calendario = Objects.requireNonNull(calendario, "calendario não pode ser nulo");
        this.enviados = Objects.requireNonNull(enviados, "enviados não pode ser nulo");
        this.notificador = Objects.requireNonNull(notificador, "notificador não pode ser nulo");
        this.clock = Objects.requireNonNull(clock, "clock não pode ser nulo");
    }

    @Override
    public void enviar() {
        Instant agora = clock.instant(); // o mesmo para todos, mesmo que os envios demorem
        for (Usuario usuario : usuarios.listarTodos()) {
            try {
                calendario.mesParaEnviar(agora, usuario.getFusoHorario())
                        .filter(mes -> !enviados.foiEnviado(usuario.getId(), mes))
                        .ifPresent(mes -> enviarPara(usuario, mes));
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING,
                        "Não foi possível enviar o relatório ao usuário " + usuario.getId() + ": " + e.getMessage());
            }
        }
    }

    private void enviarPara(Usuario usuario, YearMonth mes) {
        ResumoMensal resumo = gerarResumo.gerar(usuario, mes);
        if (resumo.estaVazio()) {
            return; // quem não usou o bot no mês não recebe uma mensagem só com zeros
        }
        notificador.notificar(usuario, Respostas.relatorioMensal(resumo));
        enviados.registrar(usuario.getId(), mes);
    }
}
