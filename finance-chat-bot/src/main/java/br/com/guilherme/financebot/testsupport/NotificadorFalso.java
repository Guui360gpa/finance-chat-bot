package br.com.guilherme.financebot.testsupport;

import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.util.ArrayList;
import java.util.List;

public class NotificadorFalso implements NotificadorPort {

    public record Envio(Usuario destinatario, String mensagem){}

    public record Pergunta(Usuario destinatario, String mensagem, Long transacaoId, List<Categoria> opcoes){}

    private final List<Pergunta> perguntas = new ArrayList<>();
    private final List<Envio> enviados = new ArrayList<>();


    @Override
    public void notificar(Usuario destinatario, String mensagem) {
        enviados.add(new Envio(destinatario,mensagem));
    }

    @Override
    public void perguntarCategoria(Usuario destinatario, String mensagem, Long transacaoId, List<Categoria> opcoes) {
        perguntas.add(new Pergunta(destinatario, mensagem, transacaoId, List.copyOf(opcoes)));
    }

    public List<Pergunta> perguntas() {
        return List.copyOf(perguntas);
    }

    public List<Envio> enviados() {
        return List.copyOf(enviados);
    }
}
