package br.com.guilherme.financebot.adapter.out.persistence;

import br.com.guilherme.financebot.domain.valueobject.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UsuarioRepositoryAdapterTest extends RepositorioTestBase {

    /** Os ids do Telegram já passaram do limite do int, então a coluna precisa ser BIGINT. */
    private static final long TELEGRAM_ID = 7_123_456_789L;

    @Test
    void devolveOUsuarioComoFoiSalvo() {
        Usuario salvo = usuarios.salvar(Usuario.novo(TELEGRAM_ID, "Guilherme", AGORA));
        irAoBanco();

        assertThat(usuarios.buscarPorTelegramId(TELEGRAM_ID)).get()
                .usingRecursiveComparison().isEqualTo(salvo);
        assertThat(salvo.getId()).isNotNull();
    }

    @Test
    void guardaOFusoDeCadaUsuario() {
        Usuario salvo = usuarios.salvar(Usuario.novo(TELEGRAM_ID, "Guilherme", AGORA));
        ZoneId lisboa = ZoneId.of("Europe/Lisbon");
        usuarios.salvar(Usuario.reconstituir(salvo.getId(), TELEGRAM_ID, "Guilherme", lisboa, AGORA));
        irAoBanco();

        assertThat(usuarios.buscarPorTelegramId(TELEGRAM_ID).orElseThrow().getFusoHorario()).isEqualTo(lisboa);
        assertThat(contar("usuario")).isEqualTo(1);
    }

    @Test
    void naoEncontraQuemNuncaEscreveu() {
        assertThat(usuarios.buscarPorTelegramId(TELEGRAM_ID)).isEmpty();
    }

    @Test
    void listaTodosNaOrdemEmQueChegaram() {
        novoUsuario(30);
        novoUsuario(10);
        novoUsuario(20);
        irAoBanco();

        assertThat(usuarios.listarTodos()).extracting(Usuario::getTelegramId).containsExactly(30L, 10L, 20L);
    }

    @Test
    void oBancoRecusaDoisUsuariosComOMesmoTelegramId() {
        novoUsuario(TELEGRAM_ID);

        assertThatThrownBy(() -> novoUsuario(TELEGRAM_ID)).isInstanceOf(DataIntegrityViolationException.class);
    }
}
