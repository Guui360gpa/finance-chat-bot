package br.com.guilherme.financebot.adapter.in.telegram;

import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.GetUpdatesResposta;
import br.com.guilherme.financebot.adapter.in.telegram.TelegramDtos.Update;
import br.com.guilherme.financebot.application.port.in.EscolherCategoriaUseCase;
import br.com.guilherme.financebot.application.port.in.PedirTrocaDeCategoriaUseCase;
import br.com.guilherme.financebot.application.port.in.ProcessarMensagemUseCase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Adapter de entrada: long polling no getUpdates. Mensagem de texto vai para o
 * ProcessarMensagemUseCase e toque num botão vai para o EscolherCategoriaUseCase ou o
 * PedirTrocaDeCategoriaUseCase, conforme o botão; toda a lógica do bot fica na aplicação.
 *
 * - Tem o próprio RestClient, com timeout de leitura MAIOR que o do long polling (o do
 *   TelegramNotificador é curto, de propósito).
 * - Só pode haver UM getUpdates ativo por bot. Rodar duas instâncias (ou o polling antigo da
 *   Etapa 0 junto com este) causa HTTP 409.
 * - O offset fica só em memória. Ao reiniciar, o Telegram reentrega o que não foi confirmado, e a
 *   idempotência (update_processado) impede o processamento em dobro.
 * - O token faz parte da URL: nada que venha do cliente HTTP é logado sem passar por ocultarToken.
 */
@Component
public class TelegramPolling implements SmartLifecycle {

    private static final Logger LOG = System.getLogger(TelegramPolling.class.getName());

    private static final int TIMEOUT_LONG_POLLING_SEGUNDOS = 30;
    private static final Duration TIMEOUT_CONEXAO = Duration.ofSeconds(5);
    private static final Duration TIMEOUT_LEITURA = Duration.ofSeconds(TIMEOUT_LONG_POLLING_SEGUNDOS + 10L);
    private static final long PAUSA_APOS_ERRO_MS = 5_000;

    private final RestClient restClient;
    private final String botToken;
    private final ProcessarMensagemUseCase processarMensagem;
    private final EscolherCategoriaUseCase escolherCategoria;
    private final PedirTrocaDeCategoriaUseCase pedirTroca;
    private final boolean habilitado;
    private final boolean simularDuplicados;

    private volatile boolean executando;
    private Thread thread;
    private Long offset; // acessado só pela thread de polling

    @Autowired
    public TelegramPolling(RestClient.Builder builder,
                           @Value("${telegram.bot-token}") String botToken,
                           @Value("${telegram.api-base-url:https://api.telegram.org}") String apiBaseUrl,
                           @Value("${telegram.polling.enabled:true}") boolean habilitado,
                           @Value("${telegram.polling.simular-duplicados:false}") boolean simularDuplicados,
                           ProcessarMensagemUseCase processarMensagem,
                           EscolherCategoriaUseCase escolherCategoria,
                           PedirTrocaDeCategoriaUseCase pedirTroca) {
        this(montarRestClient(builder, apiBaseUrl, botToken), botToken, processarMensagem, escolherCategoria, pedirTroca,
                habilitado, simularDuplicados);
    }

    /** Usado nos testes. */
    TelegramPolling(RestClient restClient, String botToken, ProcessarMensagemUseCase processarMensagem,
                    EscolherCategoriaUseCase escolherCategoria, PedirTrocaDeCategoriaUseCase pedirTroca,
                    boolean simularDuplicados) {
        this(restClient, botToken, processarMensagem, escolherCategoria, pedirTroca, true, simularDuplicados);
    }

    private TelegramPolling(RestClient restClient, String botToken, ProcessarMensagemUseCase processarMensagem,
                            EscolherCategoriaUseCase escolherCategoria, PedirTrocaDeCategoriaUseCase pedirTroca,
                            boolean habilitado, boolean simularDuplicados) {
        this.restClient = Objects.requireNonNull(restClient);
        this.botToken = exigirToken(botToken);
        this.processarMensagem = Objects.requireNonNull(processarMensagem);
        this.escolherCategoria = Objects.requireNonNull(escolherCategoria);
        this.pedirTroca = Objects.requireNonNull(pedirTroca);
        this.habilitado = habilitado;
        this.simularDuplicados = simularDuplicados;
    }

    // ---------------------------------------------------------------- ciclo de vida

    @Override
    public void start() {
        if (!habilitado) {
            LOG.log(Level.INFO, "Polling do Telegram desabilitado (telegram.polling.enabled=false).");
            return;
        }
        if (executando) {
            return;
        }
        executando = true;
        thread = new Thread(this::laco, "telegram-polling");
        thread.setDaemon(true);
        thread.start();
        LOG.log(Level.INFO, "Polling do Telegram iniciado.");
    }

    @Override
    public void stop() {
        executando = false;
        if (thread != null) {
            thread.interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return executando;
    }

    // ---------------------------------------------------------------- laço

    private void laco() {
        while (executando) {
            try {
                offset = buscarEProcessarLote(offset);
            } catch (RestClientResponseException e) {
                LOG.log(Level.WARNING, "getUpdates recusado (HTTP " + e.getStatusCode().value() + "): "
                        + ocultarToken(e.getResponseBodyAsString()) + dica(e.getStatusCode().value()));
                pausar();
            } catch (RestClientException e) {
                LOG.log(Level.WARNING, "Falha de comunicação com o Telegram: " + ocultarToken(e.getMessage()));
                pausar();
            } catch (RuntimeException e) {
                LOG.log(Level.ERROR, "Erro inesperado no polling: " + ocultarToken(e.getMessage()));
                pausar();
            }
        }
    }

    /** Uma volta do polling: pergunta ao Telegram e trata o que vier. Devolve o novo offset. */
    Long buscarEProcessarLote(Long offsetAtual) {
        GetUpdatesResposta resposta = buscarUpdates(offsetAtual);
        if (resposta == null || !resposta.ok() || resposta.result() == null) {
            throw new IllegalStateException("Resposta inesperada do getUpdates");
        }
        return tratarLote(resposta.result(), offsetAtual);
    }

    private GetUpdatesResposta buscarUpdates(Long offsetAtual) {
        String modelo = offsetAtual == null
                ? "/getUpdates?timeout={timeout}"
                : "/getUpdates?timeout={timeout}&offset={offset}";
        Object[] variaveis = offsetAtual == null
                ? new Object[]{TIMEOUT_LONG_POLLING_SEGUNDOS}
                : new Object[]{TIMEOUT_LONG_POLLING_SEGUNDOS, offsetAtual};

        return restClient.get().uri(modelo, variaveis).retrieve().body(GetUpdatesResposta.class);
    }

    /**
     * Trata os updates em ordem e devolve o offset a confirmar (maior update_id + 1).
     * O offset AVANÇA mesmo para updates ignorados ou que falharam: uma mensagem problemática
     * não pode travar o bot. A falha é registrada em log com o update_id.
     */
    Long tratarLote(List<Update> updates, Long offsetAtual) {
        Long novoOffset = offsetAtual;
        for (Update update : updates) {
            tratar(update);
            long proximo = update.updateId() + 1;
            novoOffset = novoOffset == null ? proximo : Math.max(novoOffset, proximo);
        }
        return novoOffset;
    }

    private void tratar(Update update) {
        long id = update.updateId();
        TelegramUpdateMapper.paraMensagem(update)
                .ifPresent(mensagem -> executarSemPropagar(id, () -> processarMensagem.processar(mensagem)));
        TelegramUpdateMapper.paraEscolha(update)
                .ifPresent(escolha -> executarSemPropagar(id, () -> escolherCategoria.escolher(escolha)));
        TelegramUpdateMapper.paraPedidoDeTroca(update)
                .ifPresent(pedido -> executarSemPropagar(id, () -> pedirTroca.pedir(pedido)));
        if (update.callbackQuery() != null) {
            encerrarToque(update.callbackQuery().id());
        }
    }

    private void executarSemPropagar(long updateId, Runnable casoDeUso) {
        try {
            casoDeUso.run();
            if (simularDuplicados) {
                // Só para teste manual da idempotência: entrega o mesmo update de novo.
                casoDeUso.run();
            }
        } catch (Exception e) {
            LOG.log(Level.ERROR, "Falha ao processar o update " + updateId, e);
        }
    }

    /**
     * Avisa o Telegram que o toque foi tratado. Sem isso, o botão fica com o indicador de
     * carregando. Vale para todo toque, até os que o bot ignora.
     * É só acabamento visual: uma falha aqui (por exemplo, toque antigo demais) vira log.
     */
    private void encerrarToque(String callbackQueryId) {
        try {
            restClient.post()
                    .uri("/answerCallbackQuery")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("callback_query_id", callbackQueryId))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "answerCallbackQuery falhou: " + ocultarToken(e.getMessage()));
        }
    }

    // ---------------------------------------------------------------- apoio

    private void pausar() {
        try {
            Thread.sleep(PAUSA_APOS_ERRO_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String ocultarToken(String texto) {
        return texto == null ? "" : texto.replace(botToken, "***");
    }

    private static String dica(int status) {
        return switch (status) {
            case 401 -> " (token inválido: confira TELEGRAM_BOT_TOKEN)";
            case 409 -> " (há outro getUpdates ou um webhook ativo: deixe só uma instância rodando)";
            default -> "";
        };
    }

    private static RestClient montarRestClient(RestClient.Builder builder, String apiBaseUrl, String botToken) {
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(TIMEOUT_CONEXAO).build());
        fabrica.setReadTimeout(TIMEOUT_LEITURA);
        return builder.baseUrl(apiBaseUrl + "/bot" + exigirToken(botToken)).requestFactory(fabrica).build();
    }

    private static String exigirToken(String botToken) {
        if (botToken == null || botToken.isBlank()) {
            throw new IllegalStateException(
                    "telegram.bot-token não configurado (defina a variável de ambiente TELEGRAM_BOT_TOKEN)");
        }
        return botToken;
    }
}