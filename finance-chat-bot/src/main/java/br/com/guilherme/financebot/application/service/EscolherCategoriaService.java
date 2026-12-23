package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.categorizacao.PalavraChave;
import br.com.guilherme.financebot.application.port.in.EscolhaDeCategoria;
import br.com.guilherme.financebot.application.port.in.EscolherCategoriaUseCase;
import br.com.guilherme.financebot.application.port.out.CategoriaRepository;
import br.com.guilherme.financebot.application.port.out.NotificacaoFalhouException;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.application.port.out.PublicadorDeEventos;
import br.com.guilherme.financebot.application.port.out.RegraCategoriaRepository;
import br.com.guilherme.financebot.application.port.out.TransacaoRepository;
import br.com.guilherme.financebot.application.port.out.UsuarioRepository;
import br.com.guilherme.financebot.domain.event.TransacaoCategorizadaEvent;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.RegraCategoria;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.util.Objects;
import java.util.Optional;

/**
 * Caso de uso: aplica a categoria escolhida à transação, aprende a regra para as próximas e anuncia
 * a mudança, porque ela altera o consumo do orçamento.
 *
 * Os ids vêm do botão, ou seja, de fora. Por isso a transação e a categoria são buscadas sempre
 * junto com o dono: um id de outra pessoa se comporta como um id que não existe.
 *
 * Falha ao notificar não desfaz a escolha, como no ProcessarMensagemService.
 */
public class EscolherCategoriaService implements EscolherCategoriaUseCase {

    private static final System.Logger LOG = System.getLogger(EscolherCategoriaService.class.getName());

    private final UsuarioRepository usuarios;
    private final TransacaoRepository transacoes;
    private final CategoriaRepository categorias;
    private final RegraCategoriaRepository regras;
    private final ConsultarImpactoNoOrcamento consultarImpacto;
    private final NotificadorPort notificador;
    private final PublicadorDeEventos eventos;

    public EscolherCategoriaService(UsuarioRepository usuarios, TransacaoRepository transacoes,
                                    CategoriaRepository categorias, RegraCategoriaRepository regras,
                                    ConsultarImpactoNoOrcamento consultarImpacto,
                                    NotificadorPort notificador, PublicadorDeEventos eventos) {
        this.usuarios = Objects.requireNonNull(usuarios, "usuarios não pode ser nulo");
        this.transacoes = Objects.requireNonNull(transacoes, "transacoes não pode ser nulo");
        this.categorias = Objects.requireNonNull(categorias, "categorias não pode ser nulo");
        this.regras = Objects.requireNonNull(regras, "regras não pode ser nulo");
        this.consultarImpacto = Objects.requireNonNull(consultarImpacto, "consultarImpacto não pode ser nulo");
        this.notificador = Objects.requireNonNull(notificador, "notificador não pode ser nulo");
        this.eventos = Objects.requireNonNull(eventos, "eventos não pode ser nulo");
    }

    @Override
    public void escolher(EscolhaDeCategoria escolha) {
        Objects.requireNonNull(escolha, "escolha não pode ser nula");

        // Quem nunca falou com o bot não tem transação para categorizar.
        usuarios.buscarPorTelegramId(escolha.telegramId())
                .ifPresent(usuario -> notificar(usuario, aplicar(usuario, escolha)));
    }

    /** Devolve a resposta para o usuário. */
    private String aplicar(Usuario usuario, EscolhaDeCategoria escolha) {
        Optional<Transacao> transacao = transacoes.buscarPorId(usuario.getId(), escolha.transacaoId());
        Optional<Categoria> categoria = categorias.buscarPorId(usuario.getId(), escolha.categoriaId());
        if (transacao.isEmpty() || categoria.isEmpty()) {
            return Respostas.ESCOLHA_INVALIDA;
        }
        if (transacao.get().ehDesfeita()) {
            return Respostas.TRANSACAO_DESFEITA;
        }

        boolean mudou = !categoria.get().getId().equals(transacao.get().getCategoriaId());
        transacao.get().categorizar(categoria.get().getId());
        Transacao salva = transacoes.salvar(transacao.get());
        if (mudou) { // tocar na categoria que já estava não muda orçamento nenhum
            eventos.publicar(new TransacaoCategorizadaEvent(usuario, salva));
        }

        Optional<String> palavraChave = PalavraChave.extrair(transacao.get().getDescricao(),
                regras.listarPorUsuario(usuario.getId()).stream().map(RegraCategoria::palavraChave).toList());
        palavraChave.ifPresent(palavra -> regras.salvar(new RegraCategoria(palavra, categoria.get())));
        return Respostas.categoriaEscolhida(categoria.get(), palavraChave)
                + consultarImpacto.consultar(usuario, salva)
                        .map(impacto -> "\n\n" + Respostas.impactoNoOrcamento(impacto)).orElse("");
    }

    private void notificar(Usuario usuario, String mensagem) {
        try {
            notificador.notificar(usuario, mensagem);
        } catch (NotificacaoFalhouException e) {
            LOG.log(System.Logger.Level.WARNING,
                    "Não foi possível notificar o usuário " + usuario.getId() + ": " + e.getMessage());
        }
    }
}
