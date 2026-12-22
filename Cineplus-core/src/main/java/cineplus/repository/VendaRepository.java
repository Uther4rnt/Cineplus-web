package cineplus.repository;

import cineplus.model.ResumoVenda;
import cineplus.model.Venda;
import java.util.List;

public interface VendaRepository {
    void salvar(Venda venda);
    List<ResumoVenda> listarResumos();
}
