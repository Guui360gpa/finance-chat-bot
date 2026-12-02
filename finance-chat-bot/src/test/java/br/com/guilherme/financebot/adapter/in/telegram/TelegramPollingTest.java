package br.com.guilherme.financebot.adapter.in.telegram;

import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Chat;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.From;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Message;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Update;
import br.com.guilherme.financebot.application.port.in.MensagemRecebida;
import br.com.guilherme.financebot.application.port.in.ProcessarMensagemUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TelegramPollingTest {

    private static final String TOKEN = "123456:ABC-segredo";
    private static final String BASE = "https://api.telegram.org/bot" + TOKEN;

    private final List<MensagemRecebida> recebidas = new ArrayList<>();

    private TelegramPolling polling(ProcessarMensagemUseCase casoDeUso, boolean simularDuplicados) {
        return new TelegramPolling(RestClient.create(), TOKEN, casoDeUso, simularDuplicados);
    }

    private static Update update(long id, String texto) {
        return new Update(id, new Message(new From(999L, "Guilherme", null), new Chat("private"), texto));
    }

    private List<String> textosRecebidos() {
        return recebidas.stream().map(MensagemRecebida::texto).toList();
    }

    @Test
    void processaAsMensagensEmOrdemEAvancaOOffset() {
        Long offset = polling(recebidas::add, false).tratarLote(List.of(update(101, "a"), update(102, "b")), null);

        assertThat(textosRecebidos()).containsExactly("a", "b");
        assertThat(offset).isEqualTo(103L);
    }

    @Test
    void updateSemTextoEhIgnoradoMasConfirmado() {
        Long offset = polling(recebidas::add, false).tratarLote(List.of(update(101, null)), null);

        assertThat(recebidas).isEmpty();
        assertThat(offset).isEqualTo(102L);
    }

    @Test
    void falhaEmUmUpdateNaoImpedeOsSeguintesNemTravaOOffset() {
        ProcessarMensagemUseCase casoDeUso = mensagem -> {
            if (mensagem.texto().equals("ruim")) {
                throw new IllegalStateException("boom");
            }
            recebidas.add(mensagem);
        };

        Long offset = polling(casoDeUso, false).tratarLote(List.of(update(101, "ruim"), update(102, "boa")), null);

        assertThat(textosRecebidos()).containsExactly("boa");
        assertThat(offset).isEqualTo(103L);
    }

    @Test
    void modoDeTesteEntregaCadaMensagemDuasVezes() {
        polling(recebidas::add, true).tratarLote(List.of(update(101, "a")), null);

        assertThat(recebidas).hasSize(2);
        assertThat(recebidas.get(0)).isEqualTo(recebidas.get(1));
    }

    @Test
    void loteVazioMantemOOffsetEOffsetNuncaRetrocede() {
        TelegramPolling polling = polling(recebidas::add, false);

        assertThat(polling.tratarLote(List.of(), null)).isNull();
        assertThat(polling.tratarLote(List.of(), 55L)).isEqualTo(55L);
        assertThat(polling.tratarLote(List.of(update(100, "x")), 500L)).isEqualTo(500L);
    }

    @Test
    void buscaNoTelegramInterpretaOJsonEConfirmaOOffsetNaProximaChamada() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        TelegramPolling polling = new TelegramPolling(builder.build(), TOKEN, recebidas::add, false);

        servidor.expect(requestTo(BASE + "/getUpdates?timeout=30"))
                .andRespond(withSuccess("""
                        {"ok":true,"result":[
                          {"update_id":101,"message":{"message_id":1,
                            "from":{"id":999,"is_bot":false,"first_name":"Guilherme","last_name":"Paiva"},
                            "chat":{"id":999,"type":"private"},"date":1772000000,"text":"gastei 45 no mercado"}},
                          {"update_id":102,"message":{"message_id":2,
                            "from":{"id":999,"first_name":"Guilherme"},
                            "chat":{"id":999,"type":"private"},"sticker":{"file_id":"x"}}}
                        ]}""", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(BASE + "/getUpdates?timeout=30&offset=103"))
                .andRespond(withSuccess("{\"ok\":true,\"result\":[]}", MediaType.APPLICATION_JSON));

        Long primeiro = polling.buscarEProcessarLote(null);
        Long segundo = polling.buscarEProcessarLote(primeiro);

        assertThat(recebidas).containsExactly(new MensagemRecebida(101, 999L, "Guilherme Paiva", "gastei 45 no mercado"));
        assertThat(primeiro).isEqualTo(103L);
        assertThat(segundo).isEqualTo(103L);
        servidor.verify();
    }
}