package br.com.guilherme.financebot.domain.valueobject;

/**
 * Categorias que todo usuário ganha no primeiro acesso. Fonte única dos nomes: o dicionário de
 * categorização também usa esta lista, então os dois não têm como divergir.
 *
 * Mudar aqui só afeta usuários novos; para os que já existem é preciso uma migration (ver a V2).
 */
public enum CategoriaPadrao {

    ALIMENTACAO("Alimentação"),
    TRANSPORTE("Transporte"),
    MORADIA("Moradia"),
    SAUDE("Saúde"),
    LAZER("Lazer"),
    SALARIO("Salário"),
    OUTROS("Outros");

    private final String nome;

    CategoriaPadrao(String nome) {
        this.nome = nome;
    }

    public String nome() {
        return nome;
    }
}
