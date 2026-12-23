package br.com.guilherme.financebot.application.service;

import br.com.guilherme.financebot.application.categorizacao.CategorizadorStrategy;
import br.com.guilherme.financebot.application.port.in.RegistrarTransacaoComando;
import br.com.guilherme.financebot.application.port.in.RegistrarTransacaoUseCase;
import br.com.guilherme.financebot.application.port.out.CategoriaRepository;
import br.com.guilherme.financebot.application.port.out.NotificadorPort;
import br.com.guilherme.financebot.application.port.out.PublicadorDeEventos;
import br.com.guilherme.financebot.application.port.out.TransacaoRepository;
import br.com.guilherme.financebot.domain.event.TransacaoRegistradaEvent;
import br.com.guilherme.financebot.domain.model.Transacao;
import br.com.guilherme.financebot.domain.valueobject.Categoria;
import br.com.guilherme.financebot.domain.valueobject.Usuario;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Caso de uso: categoriza, registra a transação, anuncia o registro e confirma ao usuário.
 * Com categoria, a confirmação leva um botão para trocá-la, porque o dicionário pode errar.
 * Sem categoria, vai junto com a pergunta "qual é a certa?".
 * Salva e anuncia antes de notificar: se o Telegram falhar, nem o dado nem o evento se perdem.
 * Java puro: o Clock vem de fora e as dependências são as portas.
 */

public class RegistrarTransacaoService implements RegistrarTransacaoUseCase {

    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final TransacaoRepository transacoes;
    private final CategorizadorStrategy categorizador;
    private final CategoriaRepository categorias;
    private final ConsultarImpactoNoOrcamento consultarImpacto;
    private final NotificadorPort notificador;
    private final PublicadorDeEventos eventos;
    private final Clock clock;


    public RegistrarTransacaoService(TransacaoRepository transacoes, CategorizadorStrategy categorizador,
                                     CategoriaRepository categorias, ConsultarImpactoNoOrcamento consultarImpacto,
                                     NotificadorPort notificador, PublicadorDeEventos eventos, Clock clock) {
        this.transacoes = Objects.requireNonNull(transacoes,"transacoes não pode ser nulo");
        this.categorizador = Objects.requireNonNull(categorizador, "categorizador não pode ser nulo");
        this.categorias = Objects.requireNonNull(categorias, "categorias não pode ser nulo");
        this.consultarImpacto = Objects.requireNonNull(consultarImpacto, "consultarImpacto não pode ser nulo");
        this.notificador = Objects.requireNonNull(notificador, "notificador não pode ser nulo");
        this.eventos = Objects.requireNonNull(eventos, "eventos não pode ser nulo");
        this.clock = Objects.requireNonNull(clock, "clock não pode ser nulo");
    }

    @Override
    public Transacao registrar(RegistrarTransacaoComando comando) {
        Objects.requireNonNull(comando, "comando não pode ser nulo");

        Instant agora = clock.instant();
        ZoneId fuso = comando.usuario().getFusoHorario();

        Transacao nova = Transacao.registrar(
                comando.usuario().getId(),
                comando.tipo(),
                comando.valor(),
                comando.descricao(),
                instanteDaOcorrencia(comando.data(),agora,fuso),
                comando.mensagemOriginal(),
                agora
        );

        // Vazio = "Sem categoria": a transação é gravada com categoriaId nulo.
        Optional<Categoria> categoria = categorizador.categorizar(nova.getUsuarioId(), nova.getDescricao());
        categoria.ifPresent(c -> nova.categorizar(c.getId()));

        Transacao salva = transacoes.salvar(nova);
        eventos.publicar(new TransacaoRegistradaEvent(comando.usuario(), salva));
        confirmar(comando.usuario(), salva, categoria, montarConfirmacao(comando.usuario(), salva, categoria, comando.data()));
        return salva;
    }

    private void confirmar(Usuario usuario, Transacao salva, Optional<Categoria> categoria, String confirmacao) {
        if (categoria.isPresent()) {
            notificador.oferecerTrocaDeCategoria(usuario, confirmacao, salva.getId());
            return;
        }
        List<Categoria> opcoes = categorias.listarPorUsuario(usuario.getId());
        if (opcoes.isEmpty()) {
            notificador.notificar(usuario, confirmacao);
        } else {
            notificador.perguntarCategoria(usuario,
                    confirmacao + "\n\n" + Respostas.perguntaCategoria(salva.getDescricao()), salva.getId(), opcoes);
        }
    }

    private static Instant instanteDaOcorrencia(LocalDate data, Instant agora, ZoneId fuso) {
        LocalDate hoje = LocalDate.ofInstant(agora, fuso);
        if (data.equals(hoje)) {
            return agora;
        }
        return data.atTime(LocalTime.NOON).atZone(fuso).toInstant();
    }

    private String montarConfirmacao(Usuario usuario, Transacao transacao, Optional<Categoria> categoria,
                                     LocalDate data) {
        String rotulo = transacao.ehDespesa() ? "Despesa" : "Receita";
        String descricao = transacao.getDescricao() == null ? "" : " (" + transacao.getDescricao() + ")";
        return rotulo + " registrada: " + transacao.getValor().formatar() + descricao
                + " em " + data.format(DATA_BR) + "."
                + categoria.map(c -> " Categoria: " + c.getNome() + ".").orElse("")
                + consultarImpacto.consultar(usuario, transacao)
                        .map(impacto -> "\n\n" + Respostas.impactoNoOrcamento(impacto)).orElse("");
    }
}
