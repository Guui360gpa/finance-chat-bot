package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.port.in.PedidoDeTroca;
import br.com.guilherme.financebot.application.port.in.PedirTrocaDeCategoriaUseCase;
import br.com.guilherme.financebot.application.port.out.CategoriaRepository;
import br.com.guilherme.financebot.application.port.out.NotificacaoFalhouException;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.application.port.out.TransacaoRepository;
import br.com.guilherme.financebot.application.port.out.UsuarioRepository;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.util.Objects;
import java.util.Optional;

/**
 * Caso de uso: mostra os botões de categoria para uma transação que já tem uma.
 *
 * Só pergunta, não muda nada. A troca acontece no EscolherCategoriaService, o mesmo que trata a
 * pergunta feita quando o bot não sabe a categoria.
 */
public class PedirTrocaDeCategoriaService implements PedirTrocaDeCategoriaUseCase {

    private static final System.Logger LOG = System.getLogger(PedirTrocaDeCategoriaService.class.getName());

    private final UsuarioRepository usuarios;
    private final TransacaoRepository transacoes;
    private final CategoriaRepository categorias;
    private final NotificadorPort notificador;

    public PedirTrocaDeCategoriaService(UsuarioRepository usuarios, TransacaoRepository transacoes,
                                        CategoriaRepository categorias, NotificadorPort notificador) {
        this.usuarios = Objects.requireNonNull(usuarios, "usuarios não pode ser nulo");
        this.transacoes = Objects.requireNonNull(transacoes, "transacoes não pode ser nulo");
        this.categorias = Objects.requireNonNull(categorias, "categorias não pode ser nulo");
        this.notificador = Objects.requireNonNull(notificador, "notificador não pode ser nulo");
    }

    @Override
    public void pedir(PedidoDeTroca pedido) {
        Objects.requireNonNull(pedido, "pedido não pode ser nulo");

        usuarios.buscarPorTelegramId(pedido.telegramId()).ifPresent(usuario -> {
            try {
                responder(usuario, pedido.transacaoId());
            } catch (NotificacaoFalhouException e) {
                LOG.log(System.Logger.Level.WARNING,
                        "Não foi possível notificar o usuário " + usuario.getId() + ": " + e.getMessage());
            }
        });
    }

    private void responder(Usuario usuario, long transacaoId) {
        // A busca inclui o dono: a transação de outra pessoa se comporta como uma que não existe.
        Optional<Transacao> encontrada = transacoes.buscarPorId(usuario.getId(), transacaoId);
        if (encontrada.isEmpty()) {
            notificador.notificar(usuario, Respostas.ESCOLHA_INVALIDA);
            return;
        }
        Transacao transacao = encontrada.get();
        if (transacao.ehDesfeita()) {
            notificador.notificar(usuario, Respostas.TRANSACAO_DESFEITA);
            return;
        }

        Optional<Categoria> atual = Optional.ofNullable(transacao.getCategoriaId())
                .flatMap(id -> categorias.buscarPorId(usuario.getId(), id));
        notificador.perguntarCategoria(usuario, Respostas.perguntaTroca(transacao.getDescricao(), atual),
                transacao.getId(), categorias.listarPorUsuario(usuario.getId()));
    }
}
