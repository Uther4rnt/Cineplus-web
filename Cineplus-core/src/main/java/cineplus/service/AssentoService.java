package cineplus.service;

import cineplus.exception.NegocioException;
import cineplus.model.Assento;
import cineplus.model.Sala;
import cineplus.model.Sessao;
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

    public void validarExiste(Sessao sessao, Assento assento) {
        if (!Sala.temAssento(sessao.sala(), assento)) {
            throw new NegocioException("O assento " + assento.codigo() + " não existe na " + sessao.rotuloSala() + ".");
        }
    }
    public void validarDisponivel(int idSessao, Assento assento) {
        if (listarOcupados(idSessao).contains(assento)) {
            throw new NegocioException("O assento " + assento.codigo() + " já está ocupado!");
        }
    }
}
