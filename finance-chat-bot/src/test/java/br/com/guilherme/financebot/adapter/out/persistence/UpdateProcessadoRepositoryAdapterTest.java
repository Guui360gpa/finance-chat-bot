package br.com.guilherme.financebot.adapter.out.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

class UpdateProcessadoRepositoryAdapterTest extends RepositorioTestBase {

    @Autowired
    private UpdateProcessadoRepositoryAdapter updates;

    @Test
    void soAPrimeiraVezENova() {
        assertThat(updates.registrarSeNovo(10)).isTrue();
        assertThat(updates.registrarSeNovo(10)).isFalse();
        assertThat(updates.registrarSeNovo(11)).isTrue();
    }

    /**
     * Um fake em memória não prova isto: quem desempata envios simultâneos é a chave primária do banco.
     *
     * Aqui não há o rollback automático, porque cada thread usa a sua própria conexão e uma não veria o
     * que a outra gravou sem commit. Por isso o teste limpa a tabela no fim.
     */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void deVariosEnviosSimultaneosSoUmENovo() throws Exception {
        int envios = 8;
        try (ExecutorService threads = Executors.newFixedThreadPool(envios)) {
            for (long updateId = 1; updateId <= 50; updateId++) {
                assertThat(registrarAoMesmoTempo(threads, envios, updateId)).containsOnlyOnce(true);
            }
        } finally {
            jdbc.update("DELETE FROM update_processado");
        }
    }

    private List<Boolean> registrarAoMesmoTempo(ExecutorService threads, int envios, long updateId) throws Exception {
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<Boolean>> futuros = new ArrayList<>();
        for (int i = 0; i < envios; i++) {
            futuros.add(threads.submit(() -> {
                largada.await();
                return updates.registrarSeNovo(updateId);
            }));
        }
        largada.countDown();

        List<Boolean> respostas = new ArrayList<>();
        for (Future<Boolean> futuro : futuros) {
            respostas.add(futuro.get());
        }
        return respostas;
    }
}
