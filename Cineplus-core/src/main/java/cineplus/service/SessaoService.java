package cineplus.service;

import cineplus.exception.NegocioException;
import cineplus.model.Filme;
import cineplus.model.Sessao;
import cineplus.repository.AssentoRepository;
import cineplus.repository.FilmeRepository;
import cineplus.repository.SessaoRepository;
import cineplus.repository.TransacaoManager;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class SessaoService {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final FilmeRepository filmes;
    private final SessaoRepository sessoes;
    private final AssentoRepository assentos;
    private final TransacaoManager transacao;
    private final Clock relogio;

    public SessaoService(FilmeRepository filmes, SessaoRepository sessoes, AssentoRepository assentos,
                         TransacaoManager transacao, Clock relogio) {
        this.filmes = filmes;
        this.sessoes = sessoes;
        this.assentos = assentos;
        this.transacao = transacao;
        this.relogio = relogio;
    }
    public Sessao cadastrarFilmeComSessao(String titulo, String genero, String duracao,
                                          String sala, String horario) {
        return cadastrarFilmeComSessao(titulo, genero, duracao, sala, horario, LocalDate.now(relogio));
    }
    public Sessao cadastrarFilmeComSessao(String titulo, String genero, String duracao,
                                          String sala, String horario, LocalDate data) {
        if (vazio(titulo) || vazio(genero)) {
            throw new NegocioException("Informe o título e o gênero do filme.");
        }
        if (data == null) {
            throw new NegocioException("Informe a data da sessão.");
        }
        int numeroSala = lerSala(sala);
        LocalDateTime dataHora = LocalDateTime.of(data, lerHorario(horario));
        validarSemConflito(numeroSala, dataHora, null);
        Filme novoFilme = new Filme(null, titulo.trim(), genero.trim(), duracao == null ? "" : duracao.trim());
        return transacao.executar(() -> {
            Filme filmeSalvo = filmes.salvar(novoFilme);
            return sessoes.salvar(new Sessao(null, filmeSalvo, numeroSala, dataHora, Sessao.STATUS_DISPONIVEL));
        });
    }

    public List<Sessao> listarSessoes() {
        return sessoes.listarAtivas();
    }

    public List<Filme> listarFilmes() {
        return filmes.listarFilmes();
    }
    public Sessao agendarSessao(int idFilme, String sala, String horario, LocalDate data) {
        if (data == null) {
            throw new NegocioException("Informe a data da sessão.");
        }
        Filme filme = filmes.buscarFilmePorId(idFilme)
            .orElseThrow(() -> new NegocioException("Filme não encontrado: " + idFilme));
        int numeroSala = lerSala(sala);
        LocalDateTime dataHora = LocalDateTime.of(data, lerHorario(horario));
        validarSemConflito(numeroSala, dataHora, null);
        return sessoes.salvar(new Sessao(null, filme, numeroSala, dataHora, Sessao.STATUS_DISPONIVEL));
    }

    public Filme editarFilme(int idFilme, String titulo, String genero, String duracao) {
        if (vazio(titulo) || vazio(genero)) {
            throw new NegocioException("Informe o título e o gênero do filme.");
        }
        Filme atual = filmes.buscarFilmePorId(idFilme)
            .orElseThrow(() -> new NegocioException("Filme não encontrado: " + idFilme));
        Filme alterado = new Filme(atual.id(), titulo.trim(), genero.trim(), duracao == null ? "" : duracao.trim());
        filmes.atualizarFilme(alterado);
        return alterado;
    }
    public Sessao editarSessao(int idSessao, String sala, String horario, LocalDate data) {
        Sessao atual = sessoes.buscarPorId(idSessao)
            .orElseThrow(() -> new NegocioException("Sessão não encontrada: " + idSessao));
        if (atual.estaCancelada()) {
            throw new NegocioException("Esta sessão foi cancelada e não pode ser alterada.");
        }
        if (atual.jaIniciada(LocalDateTime.now(relogio))) {
            throw new NegocioException("Não é permitido alterar sessões já iniciadas ou concluídas!");
        }
        if (data == null) {
            throw new NegocioException("Informe a data da sessão.");
        }
        int numeroSala = lerSala(sala);
        LocalDateTime dataHora = LocalDateTime.of(data, lerHorario(horario));
        if (numeroSala != atual.sala() && !assentos.listarOcupados(idSessao).isEmpty()) {
            throw new NegocioException("Esta sessão já tem ingressos vendidos; não é possível trocar a sala.");
        }
        validarSemConflito(numeroSala, dataHora, idSessao);
        sessoes.atualizarSalaEDataHora(idSessao, numeroSala, dataHora);
        return new Sessao(atual.id(), atual.filme(), numeroSala, dataHora, atual.status());
    }
    public void cancelarSessao(int idSessao) {
        Sessao sessao = sessoes.buscarPorId(idSessao)
            .orElseThrow(() -> new NegocioException("Sessão não encontrada: " + idSessao));
        if (sessao.estaCancelada()) {
            throw new NegocioException("Esta sessão já foi cancelada.");
        }
        if (sessao.jaIniciada(LocalDateTime.now(relogio))) {
            throw new NegocioException("Não é permitido cancelar sessões já iniciadas ou concluídas!");
        }
        sessoes.atualizarStatus(idSessao, Sessao.STATUS_CANCELADA);
    }
    private void validarSemConflito(int numeroSala, LocalDateTime dataHora, Integer ignorarSessao) {
        for (Sessao existente : sessoes.listarAtivas()) {
            boolean ehAPropriaSessao = ignorarSessao != null && ignorarSessao.equals(existente.id());
            if (!ehAPropriaSessao && existente.sala() == numeroSala && existente.dataHora().equals(dataHora)) {
                throw new NegocioException(String.format("Já existe uma sessão na Sala %02d em %s às %s.",
                    numeroSala, FORMATO_DATA.format(dataHora), FORMATO_HORA.format(dataHora)));
            }
        }
    }
    private static boolean vazio(String texto) {
        return texto == null || texto.isBlank();
    }
    private static int lerSala(String sala) {
        String digitos = sala == null ? "" : sala.replaceAll("[^0-9]", "");
        if (digitos.isEmpty()) {
            throw new NegocioException("Sala inválida: '" + sala + "'");
        }
        return Integer.parseInt(digitos);
    }
    private static LocalTime lerHorario(String horario) {
        try {
            return LocalTime.parse(horario == null ? "" : horario.trim());
        } catch (DateTimeParseException e) {
            throw new NegocioException("Horário inválido: '" + horario + "' (use o formato HH:mm)");
        }
    }
}
