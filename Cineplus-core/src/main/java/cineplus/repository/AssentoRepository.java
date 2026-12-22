package cineplus.repository;

import cineplus.model.Assento;
import java.util.Set;

public interface AssentoRepository {
    Set<Assento> listarOcupados(int idSessao);
}
