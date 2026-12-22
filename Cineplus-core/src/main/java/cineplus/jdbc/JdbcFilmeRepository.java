package cineplus.jdbc;

import cineplus.model.Filme;
import cineplus.repository.FilmeRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcFilmeRepository implements FilmeRepository {

    private final ConexaoJdbc conexao;

    public JdbcFilmeRepository(ConexaoJdbc conexao) {
        this.conexao = conexao;
    }
    @Override
    public Filme salvar(Filme filme) {
        String sql = "INSERT INTO Filme (titulo, genero, duracao) VALUES (?, ?, ?)";
        return conexao.comConexao("Erro ao cadastrar o filme", c -> {
            try (PreparedStatement st = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                st.setString(1, filme.titulo());
                st.setString(2, filme.genero());
                st.setString(3, filme.duracao());
                st.executeUpdate();
                try (ResultSet chaves = st.getGeneratedKeys()) {
                    if (!chaves.next()) {
                        throw new SQLException("Falha ao obter o ID do filme inserido.");
                    }
                    return new Filme(chaves.getInt(1), filme.titulo(), filme.genero(), filme.duracao());
                }
            }
        });
    }
    @Override
    public List<Filme> listarFilmes() {
        String sql = "SELECT idFilme, titulo, genero, duracao FROM Filme ORDER BY titulo, idFilme";
        return conexao.comConexao("Erro ao listar os filmes", c -> {
            try (PreparedStatement st = c.prepareStatement(sql); ResultSet rs = st.executeQuery()) {
                List<Filme> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
                return lista;
            }
        });
    }
    @Override
    public Optional<Filme> buscarFilmePorId(int idFilme) {
        String sql = "SELECT idFilme, titulo, genero, duracao FROM Filme WHERE idFilme = ?";
        return conexao.comConexao("Erro ao buscar o filme", c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                st.setInt(1, idFilme);
                try (ResultSet rs = st.executeQuery()) {
                    return rs.next() ? Optional.of(mapear(rs)) : Optional.<Filme>empty();
                }
            }
        });
    }
    @Override
    public void atualizarFilme(Filme filme) {
        String sql = "UPDATE Filme SET titulo = ?, genero = ?, duracao = ? WHERE idFilme = ?";
        conexao.comConexao("Erro ao atualizar o filme", c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                st.setString(1, filme.titulo());
                st.setString(2, filme.genero());
                st.setString(3, filme.duracao());
                st.setInt(4, filme.id());
                st.executeUpdate();
                return null;
            }
        });
    }
    private static Filme mapear(ResultSet rs) throws SQLException {
        return new Filme(rs.getInt("idFilme"), rs.getString("titulo"), rs.getString("genero"),
            rs.getString("duracao"));
    }
}
