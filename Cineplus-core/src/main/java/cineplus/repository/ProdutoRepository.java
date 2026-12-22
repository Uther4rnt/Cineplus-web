package cineplus.repository;

import cineplus.model.Produto;
import java.util.Optional;

public interface ProdutoRepository {
    Optional<Produto> buscarPorNome(String nome);
}
