package cineplus.jdbc;

import cineplus.model.Assento;
import cineplus.repository.AssentoRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

public class JdbcAssentoRepository implements AssentoRepository {

    private final ConexaoJdbc conexao;

    public JdbcAssentoRepository(ConexaoJdbc conexao) {
        this.conexao = conexao;
    }
    @Override
    public Set<Assento> listarOcupados(int idSessao) {
        String sql = "SELECT a.fila, a.numero_assento FROM Ingresso i "
            + "INNER JOIN Assento a ON i.id_assento = a.idAssento "
            + "WHERE i.id_sessao = ? AND i.status IN ('Ativo', 'Validado')";
        return conexao.comConexao("Erro ao buscar assentos ocupados", c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                st.setInt(1, idSessao);
                try (ResultSet rs = st.executeQuery()) {
                    Set<Assento> ocupados = new HashSet<>();
                    while (rs.next()) {
                        ocupados.add(Assento.parse(rs.getString("fila") + rs.getInt("numero_assento")));
                    }
                    return ocupados;
                }
            }
        });
    }
    public int obterIdOuCriar(int idSala, Assento assento) {
        String sqlBusca = "SELECT idAssento FROM Assento WHERE id_sala = ? AND fila = ? AND numero_assento = ?";
        String sqlInsere = "INSERT INTO Assento (id_sala, numero_assento, fila) VALUES (?, ?, ?)";
        return conexao.comConexao("Erro ao encontrar o Assento " + assento.codigo(), c -> {
            try (PreparedStatement busca = c.prepareStatement(sqlBusca)) {
                busca.setInt(1, idSala);
                busca.setString(2, assento.fila());
                busca.setInt(3, assento.numero());
                try (ResultSet rs = busca.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt("idAssento");
                    }
                }
            }
            try (PreparedStatement insere = c.prepareStatement(sqlInsere, Statement.RETURN_GENERATED_KEYS)) {
                insere.setInt(1, idSala);
                insere.setInt(2, assento.numero());
                insere.setString(3, assento.fila());
                insere.executeUpdate();
                try (ResultSet chaves = insere.getGeneratedKeys()) {
                    if (chaves.next()) {
                        return chaves.getInt(1);
                    }
                }
            }
            throw new SQLException("Falha ao criar o assento " + assento.codigo());
        });
    }
}
