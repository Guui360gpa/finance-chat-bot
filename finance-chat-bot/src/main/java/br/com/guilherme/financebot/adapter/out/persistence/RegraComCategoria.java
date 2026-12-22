package br.com.guilherme.financebot.adapter.out.persistence;

/** Uma linha da consulta de regras: a palavra-chave e a categoria já carregada pelo join. */
public record RegraComCategoria(String palavraChave, CategoriaEntity categoria) {
}
