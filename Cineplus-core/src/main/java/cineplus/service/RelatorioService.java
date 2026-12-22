package cineplus.service;

import cineplus.model.ResumoVenda;
import cineplus.repository.VendaRepository;
import java.util.List;

public class RelatorioService {
    private final VendaRepository vendas;

    public RelatorioService(VendaRepository vendas) {
        this.vendas = vendas;
    }
    public List<ResumoVenda> listarVendas() {
        return vendas.listarResumos();
    }
}
