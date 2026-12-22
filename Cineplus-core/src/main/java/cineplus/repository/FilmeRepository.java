package cineplus.repository;

import cineplus.model.Filme;
import java.util.List;
import java.util.Optional;

public interface FilmeRepository {

    Filme salvar(Filme filme);

    List<Filme> listarFilmes();

    Optional<Filme> buscarFilmePorId(int idFilme);

    void atualizarFilme(Filme filme);
}
