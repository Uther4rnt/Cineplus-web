package cineplus.jdbc;

import cineplus.model.Produto;
import cineplus.repository.ProdutoRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Optional;

public class JdbcProdutoRepository implements ProdutoRepository {

    private final ConexaoJdbc conexao;

    public JdbcProdutoRepository(ConexaoJdbc conexao) {
        this.conexao = conexao;
    }
    @Override
    public Optional<Produto> buscarPorNome(String nome) {
        String sql = "SELECT idproduto, nome, preco FROM Produto WHERE nome = ?";
        return conexao.comConexao("Erro ao buscar o produto", c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                st.setString(1, nome);
                try (ResultSet rs = st.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(new Produto(rs.getInt("idproduto"), rs.getString("nome"),
                            rs.getBigDecimal("preco")));
                    }
                    return Optional.<Produto>empty();
                }
            }
        });
    }
}
