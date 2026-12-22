package cineplus.repository;

import cineplus.model.ItemEstoque;
import java.util.List;

public interface EstoqueRepository {
    List<ItemEstoque> listar();
    int quantidadeDisponivel(int idProduto);
    void definirQuantidade(int idProduto, int novaQuantidade);
    void baixar(int idProduto, int quantidade);
}
