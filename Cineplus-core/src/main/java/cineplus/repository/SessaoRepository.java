package cineplus.repository;

import cineplus.model.Sessao;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SessaoRepository {

    Sessao salvar(Sessao sessao);

    List<Sessao> listarAtivas();

    Optional<Sessao> buscarPorId(int idSessao);

    void atualizarStatus(int idSessao, String novoStatus);

    void atualizarSalaEDataHora(int idSessao, int sala, LocalDateTime dataHora);
}
