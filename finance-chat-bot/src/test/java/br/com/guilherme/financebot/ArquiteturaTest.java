package br.com.guilherme.financebot;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * A regra de dependência do projeto, conferida a cada build: as dependências só apontam para dentro
 * (adapter, depois application, depois domain). Os detalhes estão no ESTRUTURA_PACOTES.md.
 */
class ArquiteturaTest {

    private static final String RAIZ = "br.com.guilherme.financebot";
    private static final String DOMAIN = RAIZ + ".domain..";
    private static final String APPLICATION = RAIZ + ".application..";
    private static final String CONFIG = RAIZ + ".config..";

    /** Aceito em qualquer camada porque só age na compilação: escreve os getters e não vai junto com o bot. */
    private static final String LOMBOK = "lombok..";

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests()).importPackages(RAIZ);

    @Test
    void oDominioSoUsaJavaPuro() {
        classes().that().resideInAPackage(DOMAIN)
                .should().onlyDependOnClassesThat().resideInAnyPackage(DOMAIN, "java..", LOMBOK)
                .because("a regra de negócio não pode depender de Spring, JPA, Telegram nem das outras camadas")
                .check(CLASSES);
    }

    @Test
    void aAplicacaoSoUsaODominioEJavaPuro() {
        classes().that().resideInAPackage(APPLICATION)
                .should().onlyDependOnClassesThat().resideInAnyPackage(APPLICATION, DOMAIN, "java..", LOMBOK)
                .because("os casos de uso falam com o banco e com o Telegram só pelas portas")
                .check(CLASSES);
    }

    @Test
    void osAdaptersNaoConhecemAMontagem() {
        noClasses().that().resideInAPackage(RAIZ + ".adapter..")
                .should().dependOnClassesThat().resideInAPackage(CONFIG)
                .check(CLASSES);
    }

    @Test
    void entradaESaidaNaoSeConhecem() {
        noClasses().that().resideInAPackage(RAIZ + ".adapter.in..")
                .should().dependOnClassesThat().resideInAPackage(RAIZ + ".adapter.out..")
                .because("quem recebe a mensagem passa pelos casos de uso, e não direto ao banco")
                .check(CLASSES);
        noClasses().that().resideInAPackage(RAIZ + ".adapter.out..")
                .should().dependOnClassesThat().resideInAPackage(RAIZ + ".adapter.in..")
                .check(CLASSES);
    }

    @Test
    void osPacotesDoDominioNaoFormamCiclos() {
        slices().matching(RAIZ + ".domain.(*)..").should().beFreeOfCycles().check(CLASSES);
    }

    /**
     * O ArchUnit lê os .class, e um import sem uso não chega lá. Por isso os imports são conferidos no
     * código-fonte.
     */
    @ParameterizedTest
    @ValueSource(strings = {"domain", "application"})
    void nemImportSemUsoDeFora(String camada) throws IOException {
        Path pasta = Path.of("src/main/java", RAIZ.split("\\.")).resolve(camada);
        List<String> proibidos;
        try (Stream<Path> arquivos = Files.walk(pasta)) {
            proibidos = arquivos.filter(arquivo -> arquivo.toString().endsWith(".java"))
                    .flatMap(arquivo -> importsDe(arquivo)
                            .filter(nome -> !permitido(camada, nome))
                            .map(nome -> arquivo.getFileName() + " importa " + nome))
                    .toList();
        }

        assertThat(proibidos).isEmpty();
    }

    private static Stream<String> importsDe(Path arquivo) {
        try {
            return Files.readAllLines(arquivo).stream()
                    .filter(linha -> linha.startsWith("import "))
                    .map(linha -> linha.replaceFirst("^import (static )?", ""));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean permitido(String camada, String nome) {
        return nome.startsWith("java.") || nome.startsWith("lombok.")
                || nome.startsWith(RAIZ + ".domain.") || nome.startsWith(RAIZ + "." + camada + ".");
    }
}
