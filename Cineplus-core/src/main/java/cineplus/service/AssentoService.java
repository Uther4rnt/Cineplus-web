package cineplus.service;

import cineplus.exception.NegocioException;
import cineplus.model.Assento;
import cineplus.repository.AssentoRepository;
import java.util.Set;
public class AssentoService {

    private final AssentoRepository assentos;
    public AssentoService(AssentoRepository assentos) {
        this.assentos = assentos;
    }
    public Set<Assento> listarOcupados(int idSessao) {
        return assentos.listarOcupados(idSessao);
    }
    public void validarDisponivel(int idSessao, Assento assento) {
        if (listarOcupados(idSessao).contains(assento)) {
            throw new NegocioException("O assento " + assento.codigo() + " já está ocupado!");
        }
    }
}
