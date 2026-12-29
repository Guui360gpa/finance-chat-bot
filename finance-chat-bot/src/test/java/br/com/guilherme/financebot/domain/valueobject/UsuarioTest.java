package br.com.guilherme.financebot.domain.valueobject;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

public class UsuarioTest {

    private static final Instant AGORA = Instant.parse("2026-11-04T12:00:00Z");

    @Test
    void novoUsuarioUsaFusoPadraoESemId() {
        Usuario u = Usuario.novo(123456L, "Guilherme", AGORA);

        assertThat(u.getId()).isNull();
        assertThat(u.getTelegramId()).isEqualTo(123456L);
        assertThat(u.getNome()).isEqualTo("Guilherme");
        assertThat(u.getFusoHorario()).isEqualTo(ZoneId.of("America/Sao_Paulo"));
        assertThat(u.getCriadoEm()).isEqualTo(AGORA);
    }

    @Test
    void nomeEhOpcionalENormalizado() {
        assertThat(Usuario.novo(1L, null, AGORA).getNome()).isNull();
        assertThat(Usuario.novo(1L, "   ", AGORA).getNome()).isNull();
        assertThat(Usuario.novo(1L, "  Ana  ", AGORA).getNome()).isEqualTo("Ana");
    }

    /** No Telegram, nome e sobrenome juntos passam de 100 caracteres. Recusar deixaria a pessoa sem resposta. */
    @Test
    void nomeLongoEhCortadoSemPartirUmEmoji() {
        assertThat(Usuario.novo(1L, "a".repeat(100), AGORA).getNome()).isEqualTo("a".repeat(100));
        assertThat(Usuario.novo(1L, "a".repeat(129), AGORA).getNome()).isEqualTo("a".repeat(100));
        assertThat(Usuario.novo(1L, "a".repeat(99) + "🍕🍕", AGORA).getNome()).isEqualTo("a".repeat(99) + "🍕");
    }

    @Test
    void reconstituirPreservaFusoEId() {
        Usuario u = Usuario.reconstituir(5L, 1L, "Ana", ZoneId.of("America/Manaus"), AGORA);

        assertThat(u.getId()).isEqualTo(5L);
        assertThat(u.getFusoHorario()).isEqualTo(ZoneId.of("America/Manaus"));
    }


}
