package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.CategoriaComPalavras;
import br.com.guilherme.financebot.application.port.in.ResultadoNovaCategoria;
import br.com.guilherme.financebot.application.port.in.ResultadoOrcamento;
import br.com.guilherme.financebot.domain.model.Extrato;
import br.com.guilherme.financebot.domain.model.ResumoMensal;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.ConsumoOrcamento;
import br.com.guilherme.financebot.domain.valueobject.Dinheiro;
import br.com.guilherme.financebot.domain.valueobject.GastoPorCategoria;
import br.com.guilherme.financebot.domain.valueobject.NivelAlerta;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

public final class Respostas {


    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final Locale PT_BR = Locale.of("pt", "BR");

    static final String AJUDA = """
            Eu registro suas despesas e receitas. Escreva do jeito que você falaria:
            - gastei 45 no mercado
            - uber 23,50
            - recebi 3000 salário
            - paguei 89,90 na farmácia ontem

            Comandos:
            /hoje mostra o que você registrou hoje
            /resumo mostra como está o seu mês até agora
            /categorias mostra as categorias e o que eu já aprendi
            /categorias nova Pets cria uma categoria sua
            /orcamento alimentação 800 define quanto você quer gastar por mês numa categoria
            /desfazer desfaz a última transação que você registrou""";

    /** O Telegram recusa mensagens com mais de 4096 caracteres, e as palavras aprendidas só crescem. */
    static final int MAX_PALAVRAS_POR_CATEGORIA = 8;

    /** Pelo mesmo motivo: não há limite de categorias próprias. As que passam disto são somadas numa linha. */
    static final int MAX_CATEGORIAS_NO_RESUMO = 20;

    static final String COMANDO_INDISPONIVEL =
            "Esse comando ainda não está disponível. Por enquanto, envie despesas e receitas, "
                    + "por exemplo: gastei 45 no mercado";

    static final String COMO_USAR_ORCAMENTO =
            "Para definir um orçamento, envie a categoria e o limite do mês. "
                    + "Exemplo: /orcamento alimentação 800";

    static final String COMO_USAR_CATEGORIAS =
            "Para ver as suas categorias, envie /categorias. "
                    + "Para criar uma, envie o nome dela. Exemplo: /categorias nova Pets";

    static final String NADA_PARA_DESFAZER = "Você não tem nenhuma transação para desfazer.";

    /** Não diz se o id não existe ou se é de outra pessoa: isso seria contar o que não é da conta de quem tocou. */
    static final String ESCOLHA_INVALIDA = "Não encontrei essa transação ou essa categoria, então não mudei nada.";

    static final String TRANSACAO_DESFEITA = "Essa transação foi desfeita, então não mudei a categoria.";

    private Respostas() {
    }

    static String valorSemDescricao(Dinheiro valor) {
        return "Entendi o valor " + valor.formatar() + ", mas faltou a descrição. "
                + "Exemplo: gastei 45 no mercado";
    }

    static String valorAcimaDoLimite() {
        return "Esse valor é alto demais. O máximo que consigo registrar é "
                + Transacao.VALOR_MAXIMO.formatar() + ".";
    }

    static String perguntaCategoria(String descricao) {
        String assunto = descricao == null ? "" : " de \"" + descricao + "\"";
        return "Não sei a categoria" + assunto + ". Qual é a certa?";
    }

    static String perguntaTroca(String descricao, Optional<Categoria> atual) {
        String assunto = descricao == null ? "" : " de \"" + descricao + "\"";
        return "Qual é a categoria certa" + assunto + "?"
                + atual.map(categoria -> " Agora está em " + categoria.getNome() + ".").orElse("");
    }

    static String categoriaEscolhida(Categoria categoria, Optional<String> palavraAprendida) {
        return "Anotado! " + palavraAprendida
                .map(palavra -> "Da próxima vez, \"" + palavra + "\" já vai direto para " + categoria.getNome() + ".")
                .orElse("Categoria: " + categoria.getNome() + ".");
    }

    /** Resposta do /orcamento. */
    static String orcamento(ResultadoOrcamento resultado) {
        return switch (resultado) {
            case ResultadoOrcamento.Definido definido -> orcamentoDefinido(definido);
            case ResultadoOrcamento.CategoriaDesconhecida desconhecida -> desconhecida.disponiveis().isEmpty()
                    ? "Você ainda não tem categorias."
                    : "Não encontrei essa categoria. As suas são: " + desconhecida.disponiveis().stream()
                            .map(Categoria::getNome).collect(Collectors.joining(", ")) + ".";
        };
    }

    private static String orcamentoDefinido(ResultadoOrcamento.Definido definido) {
        String inicio = "Orçamento de " + definido.categoria().getNome();
        String limite = definido.limite().formatar() + " por mês.";
        return definido.limiteAnterior()
                .filter(anterior -> !anterior.equals(definido.limite()))
                .map(anterior -> inicio + " alterado de " + anterior.formatar() + " para " + limite)
                .orElse(inicio + ": " + limite);
    }

    /** Resposta do /desfazer. Mostra qual foi, para a pessoa perceber se não era a que ela esperava. */
    static String transacaoDesfeita(Transacao transacao, ZoneId fuso) {
        String descricao = transacao.getDescricao() == null ? "" : " (" + transacao.getDescricao() + ")";
        return (transacao.ehDespesa() ? "Despesa" : "Receita") + " desfeita: " + transacao.getValor().formatar()
                + descricao + " em " + LocalDate.ofInstant(transacao.getOcorridaEm(), fuso).format(DATA_BR) + ".";
    }

    /** Entra na resposta de cada gasto: quanto do orçamento já foi. */
    static String impactoNoOrcamento(ImpactoNoOrcamento impacto) {
        ConsumoOrcamento consumo = impacto.consumo();
        return "Você já gastou " + consumo.percentual() + "% do " + nomeDoOrcamento(impacto)
                + " (" + consumo.gasto().formatar() + " de " + consumo.limite().formatar() + ").";
    }

    /** Sem valores: o alerta chega logo depois da resposta do gasto, que já mostra quanto foi. */
    static String alertaOrcamento(ImpactoNoOrcamento impacto, NivelAlerta nivel) {
        return "Atenção: o " + nomeDoOrcamento(impacto) + switch (nivel) {
            case ATENCAO -> " já chegou a " + nivel.percentual() + "%.";
            case LIMITE -> " acabou.";
        };
    }

    /** Cita o mês porque nem sempre é o atual: um gasto de "ontem" pode ser do mês passado. */
    private static String nomeDoOrcamento(ImpactoNoOrcamento impacto) {
        return "orçamento de " + impacto.categoria().getNome() + " de "
                + nomeDoMes(impacto.mes());
    }

    private static String nomeDoMes(YearMonth mes) {
        return mes.getMonth().getDisplayName(TextStyle.FULL, PT_BR);
    }

    /** Resposta do /resumo. "Até agora" porque o mês ainda não acabou. */
    static String resumoAteAgora(ResumoMensal resumo) {
        String mes = nomeDoMes(resumo.mes());
        if (resumo.estaVazio()) {
            return "Nenhuma transação registrada em " + mes + " até agora.";
        }
        return mes.substring(0, 1).toUpperCase(PT_BR) + mes.substring(1) + " até agora"
                + "\n\n" + totais(resumo.extrato())
                + listaDeGastos("Gastos por categoria:", resumo.porCategoria());
    }

    /**
     * O relatório que chega sozinho no dia 1. O mês acabou, então fecha com o balanço dos orçamentos, e as
     * categorias sem gasto ficam fora da lista: elas não dizem para onde o dinheiro foi.
     */
    static String relatorioMensal(ResumoMensal resumo) {
        List<GastoPorCategoria> comGasto = resumo.porCategoria().stream()
                .filter(linha -> linha.gasto().ehPositivo()).toList();
        return "Relatório de " + nomeDoMes(resumo.mes())
                + "\n\n" + totais(resumo.extrato())
                + listaDeGastos("Onde o dinheiro foi:", comGasto)
                + balancoDosOrcamentos(resumo);
    }

    /** Vazio se o usuário não definiu nenhum orçamento. */
    private static String balancoDosOrcamentos(ResumoMensal resumo) {
        long total = resumo.categoriasComOrcamento();
        long dentro = resumo.categoriasDentroDoOrcamento();
        if (total == 0) {
            return "";
        }
        String onde;
        if (total == 1) {
            onde = " na única categoria que tem um.";
        } else if (dentro == 0 || dentro == total) {
            onde = " nas " + total + " categorias que têm um.";
        } else {
            onde = " em " + dentro + " de " + total + " categorias.";
        }
        return "\n\nVocê " + (dentro == 0 ? "passou" : "ficou dentro") + " do orçamento" + onde;
    }

    /** Uma linha por categoria, na ordem recebida. Vazio, sem nem o título, se não há o que listar. */
    private static String listaDeGastos(String titulo, List<GastoPorCategoria> gastos) {
        if (gastos.isEmpty()) {
            return "";
        }
        StringBuilder texto = new StringBuilder("\n\n" + titulo);
        gastos.stream().limit(MAX_CATEGORIAS_NO_RESUMO).forEach(gasto -> texto
                .append("\n- ").append(gasto.categoria().map(Categoria::getNome).orElse("Sem categoria"))
                .append(": ").append(gasto.gasto().formatar())
                .append(gasto.consumo().map(Respostas::parteDoOrcamento).orElse("")));

        int restantes = gastos.size() - MAX_CATEGORIAS_NO_RESUMO;
        if (restantes > 0) {
            Dinheiro soma = gastos.stream().skip(MAX_CATEGORIAS_NO_RESUMO)
                    .map(GastoPorCategoria::gasto).reduce(Dinheiro.zero(), Dinheiro::somar);
            texto.append("\n- Mais ").append(restantes).append(restantes == 1 ? " categoria: " : " categorias: ")
                    .append(soma.formatar());
        }
        return texto.toString();
    }

    private static String parteDoOrcamento(ConsumoOrcamento consumo) {
        return " (" + consumo.percentual() + "% de " + consumo.limite().formatar() + ")";
    }

    private static String totais(Extrato extrato) {
        return "Receitas: " + extrato.totalReceitas().formatar()
                + "\nDespesas: " + extrato.totalDespesas().formatar()
                + "\nSaldo: " + extrato.saldo().formatar();
    }

    /** Resposta do /categorias: uma por linha, com as palavras que o usuário ensinou. */
    static String categorias(List<CategoriaComPalavras> categorias) {
        if (categorias.isEmpty()) {
            return "Você ainda não tem categorias.";
        }
        boolean aprendeuAlgo = categorias.stream().anyMatch(c -> !c.palavras().isEmpty());
        StringBuilder texto = new StringBuilder(aprendeuAlgo
                ? "Suas categorias e as palavras que você me ensinou:" : "Suas categorias:");
        for (CategoriaComPalavras item : categorias) {
            texto.append("\n- ").append(item.categoria().getNome());
            if (!item.palavras().isEmpty()) {
                texto.append(": ").append(resumir(item.palavras()));
            }
        }
        return texto.toString();
    }

    /** Resposta do /categorias nova. */
    static String novaCategoria(ResultadoNovaCategoria resultado) {
        return switch (resultado) {
            case ResultadoNovaCategoria.Criada criada -> "Categoria " + criada.categoria().getNome() + " criada. "
                    + "Ela já aparece nos botões quando eu perguntar a categoria de um gasto.";
            case ResultadoNovaCategoria.JaExiste repetida ->
                    "Você já tem a categoria " + repetida.existente().getNome() + ".";
            case ResultadoNovaCategoria.NomeVazio vazio -> COMO_USAR_CATEGORIAS;
            case ResultadoNovaCategoria.NomeLongoDemais longo ->
                    "Esse nome é longo demais. O máximo são " + longo.maximo() + " caracteres.";
        };
    }

    private static String resumir(List<String> palavras) {
        int restantes = palavras.size() - MAX_PALAVRAS_POR_CATEGORIA;
        if (restantes <= 0) {
            return String.join(", ", palavras);
        }
        return String.join(", ", palavras.subList(0, MAX_PALAVRAS_POR_CATEGORIA)) + " e mais " + restantes;
    }

    /** Resposta do /hoje: lista do dia e totais. */
    static String extratoDoDia(LocalDate data, Extrato extrato) {
        String dia = data.format(DATA_BR);
        if (extrato.estaVazio()) {
            return "Nenhuma transação registrada hoje (" + dia + ").";
        }

        StringBuilder texto = new StringBuilder("Hoje (" + dia + "):");
        for (Transacao transacao : extrato.transacoes()) {
            texto.append("\n- ")
                    .append(transacao.ehDespesa() ? "Despesa" : "Receita")
                    .append(": ").append(transacao.getValor().formatar());
            if (transacao.getDescricao() != null) {
                texto.append(" (").append(transacao.getDescricao()).append(")");
            }
        }
        return texto.append("\n\n").append(totais(extrato)).toString();
    }
}
