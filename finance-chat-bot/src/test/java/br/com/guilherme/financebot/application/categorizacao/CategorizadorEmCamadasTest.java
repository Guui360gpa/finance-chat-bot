package br.com.guilherme.financebot.application.categorizacao;

import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.testsupport.CategoriaRepositoryEmMemoria;
import br.com.guilherme.financebot.testsupport.RegraCategoriaRepositoryEmMemoria;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class CategorizadorEmCamadasTest {

    private static final Long GUILHERME = 1L;

    @Nested
    @DisplayName("Mecânica da cadeia (estratégias falsas)")
    class Mecanica {

        private final Categoria lazer = Categoria.reconstruir(1L, GUILHERME, "Lazer");
        private final Categoria moradia = Categoria.reconstruir(2L, GUILHERME, "Moradia");

        private final CategorizadorStrategy naoSabe = (usuarioId, descricao) -> Optional.empty();
        private final CategorizadorStrategy dizLazer = (usuarioId, descricao) -> Optional.of(lazer);
        private final CategorizadorStrategy dizMoradia = (usuarioId, descricao) -> Optional.of(moradia);

        @Test
        void aPrimeiraQueSabeGanha() {
            var cadeia = new CategorizadorEmCamadas(List.of(naoSabe, dizLazer, dizMoradia));

            assertThat(cadeia.categorizar(GUILHERME, "qualquer coisa")).contains(lazer);
        }

        @Test
        void seNenhumaSabeDevolveVazio() {
            var cadeia = new CategorizadorEmCamadas(List.of(naoSabe, naoSabe));

            assertThat(cadeia.categorizar(GUILHERME, "qualquer coisa")).isEmpty();
        }

        @Test
        void naoConsultaAsSeguintesDepoisDeAchar() {
            CategorizadorStrategy naoDeveriaSerChamada = (usuarioId, descricao) -> {
                throw new AssertionError("a cadeia deveria ter parado antes");
            };
            var cadeia = new CategorizadorEmCamadas(List.of(dizLazer, naoDeveriaSerChamada));

            assertThat(cadeia.categorizar(GUILHERME, "qualquer coisa")).contains(lazer);
        }
    }

    @Nested
    @DisplayName("Camadas reais: regra do usuário, depois dicionário")
    class CamadasReais {

        private final CategoriaRepositoryEmMemoria categorias = new CategoriaRepositoryEmMemoria();
        private final RegraCategoriaRepositoryEmMemoria regras = new RegraCategoriaRepositoryEmMemoria();
        private final Categoria alimentacao = categorias.adicionar(GUILHERME, "Alimentação");
        private final Categoria casa = categorias.adicionar(GUILHERME, "Casa");

        private final CategorizadorStrategy cadeia = new CategorizadorEmCamadas(List.of(
                new RegraDoUsuarioStrategy(regras), new DicionarioPadraoStrategy(categorias)));

        @Test
        void semRegraValeODicionario() {
            assertThat(cadeia.categorizar(GUILHERME, "mercado")).contains(alimentacao);
        }

        @Test
        void aRegraDoUsuarioVenceODicionario() {
            regras.adicionar("mercado", casa);

            assertThat(cadeia.categorizar(GUILHERME, "mercado")).contains(casa);
        }

        @Test
        void aRegraVenceMesmoSendoMaisCurtaQueAExpressaoDoDicionario() {
            regras.adicionar("uber", casa);

            assertThat(cadeia.categorizar(GUILHERME, "uber eats")).contains(casa);
        }

        @Test
        void descricaoDesconhecidaFicaSemCategoria() {
            assertThat(cadeia.categorizar(GUILHERME, "presente da maria")).isEmpty();
        }
    }
}
