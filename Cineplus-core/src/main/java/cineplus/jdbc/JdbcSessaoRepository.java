package cineplus.jdbc;

import cineplus.model.Filme;
import cineplus.model.Sessao;
import cineplus.repository.SessaoRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JdbcSessaoRepository implements SessaoRepository {

    static final LocalDate DATA_LEGADA = LocalDate.EPOCH;

    private static final Pattern PADRAO_DATA_HORA =
        Pattern.compile("(?:(\\d{4})-(\\d{1,2})-(\\d{1,2})[ T])?(\\d{1,2}):(\\d{2})");

    private static final String SELECT_SESSAO =
        "SELECT s.idsessao, s.id_sala, s.data_hora, s.status, f.idFilme, f.titulo, f.genero, f.duracao "
        + "FROM Sessao s INNER JOIN Filme f ON s.id_filme = f.idFilme ";

    private final ConexaoJdbc conexao;

    public JdbcSessaoRepository(ConexaoJdbc conexao) {
        this.conexao = conexao;
    }
    @Override
    public Sessao salvar(Sessao sessao) {
        String sql = "INSERT INTO Sessao (id_filme, id_sala, data_hora, status) VALUES (?, ?, ?, ?)";
        return conexao.comConexao("Erro ao cadastrar a sessão", c -> {
            try (PreparedStatement st = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                st.setInt(1, sessao.filme().id());
                st.setInt(2, sessao.sala());
                st.setTimestamp(3, Timestamp.valueOf(sessao.dataHora())); 
                st.setString(4, sessao.status());
                st.executeUpdate();
                try (ResultSet chaves = st.getGeneratedKeys()) {
                    if (!chaves.next()) {
                        throw new SQLException("Falha ao obter o ID da sessão inserida.");
                    }
                    return new Sessao(chaves.getInt(1), sessao.filme(), sessao.sala(),
                        sessao.dataHora(), sessao.status());
                }
            }
        });
    }
    @Override
    public List<Sessao> listarAtivas() {
        String sql = SELECT_SESSAO + "WHERE (s.status IS NULL OR s.status <> ?) ORDER BY s.idsessao";
        return conexao.comConexao("Erro ao listar as sessões", c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                st.setString(1, Sessao.STATUS_CANCELADA);
                try (ResultSet rs = st.executeQuery()) {
                    List<Sessao> lista = new ArrayList<>();
                    while (rs.next()) {
                        lista.add(mapear(rs));
                    }
                    return lista;
                }
            }
        });
    }
    @Override
    public Optional<Sessao> buscarPorId(int idSessao) {
        String sql = SELECT_SESSAO + "WHERE s.idsessao = ?";
        return conexao.comConexao("Erro ao buscar a sessão", c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                st.setInt(1, idSessao);
                try (ResultSet rs = st.executeQuery()) {
                    return rs.next() ? Optional.of(mapear(rs)) : Optional.<Sessao>empty();
                }
            }
        });
    }
    @Override
    public void atualizarStatus(int idSessao, String novoStatus) {
        String sql = "UPDATE Sessao SET status = ? WHERE idsessao = ?";
        conexao.comConexao("Erro ao atualizar o status da sessão", c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                st.setString(1, novoStatus);
                st.setInt(2, idSessao);
                st.executeUpdate();
                return null;
            }
        });
    }
    @Override
    public void atualizarSalaEDataHora(int idSessao, int sala, LocalDateTime dataHora) {
        String sql = "UPDATE Sessao SET id_sala = ?, data_hora = ? WHERE idsessao = ?";
        conexao.comConexao("Erro ao atualizar a sessão", c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                st.setInt(1, sala);
                st.setTimestamp(2, Timestamp.valueOf(dataHora));
                st.setInt(3, idSessao);
                st.executeUpdate();
                return null;
            }
        });
    }
    private static Sessao mapear(ResultSet rs) throws SQLException {
        Filme filme = new Filme(rs.getInt("idFilme"), rs.getString("titulo"),
            rs.getString("genero"), rs.getString("duracao"));
        return new Sessao(rs.getInt("idsessao"), filme, rs.getInt("id_sala"),
            lerDataHora(rs.getString("data_hora")), rs.getString("status"));
    }

    public static LocalDateTime lerDataHora(String texto) throws SQLException {
        Matcher m = texto == null ? null : PADRAO_DATA_HORA.matcher(texto);
        if (m == null || !m.find()) {
            throw new SQLException("Data/hora inválida na tabela Sessao: " + texto);
        }
        try {
            LocalTime hora = LocalTime.of(Integer.parseInt(m.group(4)), Integer.parseInt(m.group(5)));
            LocalDate data = DATA_LEGADA;
            if (m.group(1) != null) {
                try {
                    data = LocalDate.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                        Integer.parseInt(m.group(3)));
                } catch (DateTimeException zerada) {
                   
                }
            }
            return LocalDateTime.of(data, hora);
        } catch (DateTimeException e) {
            throw new SQLException("Data/hora inválida na tabela Sessao: " + texto, e);
        }
    }
}
