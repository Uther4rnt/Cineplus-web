package cineplus.jdbc;

import cineplus.exception.NegocioException;
import cineplus.model.ItemEstoque;
import cineplus.model.Produto;
import cineplus.repository.EstoqueRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class JdbcEstoqueRepository implements EstoqueRepository {

    private final ConexaoJdbc conexao;

    public JdbcEstoqueRepository(ConexaoJdbc conexao) {
        this.conexao = conexao;
    }
    @Override
    public List<ItemEstoque> listar() {
        String sql = "SELECT p.idproduto, p.nome, p.preco, e.quantidade_atual "
            + "FROM Estoque e INNER JOIN Produto p ON e.id_produto = p.idproduto ORDER BY p.idproduto";
        return conexao.comConexao("Erro ao listar o estoque", c -> {
            try (PreparedStatement st = c.prepareStatement(sql); ResultSet rs = st.executeQuery()) {
                List<ItemEstoque> lista = new ArrayList<>();
                while (rs.next()) {
                    Produto produto = new Produto(rs.getInt("idproduto"), rs.getString("nome"),
                        rs.getBigDecimal("preco"));
                    lista.add(new ItemEstoque(produto, rs.getInt("quantidade_atual")));
                }
                return lista;
            }
        });
    }
    @Override
    public int quantidadeDisponivel(int idProduto) {
        String sql = "SELECT quantidade_atual FROM Estoque WHERE id_produto = ?";
        return conexao.comConexao("Erro ao consultar a quantidade em estoque", c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                st.setInt(1, idProduto);
                try (ResultSet rs = st.executeQuery()) {
                    return rs.next() ? rs.getInt("quantidade_atual") : 0;
                }
            }
        });
    }
    @Override
    public void definirQuantidade(int idProduto, int novaQuantidade) {
        String sql = "UPDATE Estoque SET quantidade_atual = ? WHERE id_produto = ?";
        conexao.comConexao("Erro ao atualizar o estoque", c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                st.setInt(1, novaQuantidade);
                st.setInt(2, idProduto);
                if (st.executeUpdate() == 0) {
                    throw new NegocioException("Produto sem registro de estoque: " + idProduto);
                }
                return null;
            }
        });
    }
    @Override
    public void baixar(int idProduto, int quantidade) {
        String sql = "UPDATE Estoque SET quantidade_atual = quantidade_atual - ? "
            + "WHERE id_produto = ? AND quantidade_atual >= ?";
        conexao.comConexao("Erro ao dar baixa no estoque", c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                st.setInt(1, quantidade);
                st.setInt(2, idProduto);
                st.setInt(3, quantidade);
                if (st.executeUpdate() == 0) {
                    throw new NegocioException("Estoque insuficiente para o produto " + idProduto + "!");
                }
                return null;
            }
        });
    }
}
