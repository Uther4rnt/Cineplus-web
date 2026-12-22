package cineplus.service;

import cineplus.exception.NegocioException;
import cineplus.model.ItemEstoque;
import cineplus.repository.EstoqueRepository;
import java.util.List;
public class EstoqueService {

    private final EstoqueRepository estoque;

    public EstoqueService(EstoqueRepository estoque) {
        this.estoque = estoque;
    }
    public List<ItemEstoque> listar() {
        return estoque.listar();
    }
    public void definirQuantidade(int idProduto, int novaQuantidade) {
        if (novaQuantidade < 0) {
            throw new NegocioException("A quantidade não pode ser negativa!");
        }
        estoque.definirQuantidade(idProduto, novaQuantidade);
    }
}
