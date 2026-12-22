package cineplus.jdbc;

import cineplus.exception.NegocioException;
import cineplus.exception.PersistenciaException;
import cineplus.model.Assento;
import cineplus.model.ItemVenda;
import cineplus.model.ResumoVenda;
import cineplus.model.Venda;
import cineplus.repository.VendaRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JdbcVendaRepository implements VendaRepository {

    static final String STATUS_INGRESSO_VENDIDO = "Validado";

    private final ConexaoJdbc conexao;
    private final JdbcAssentoRepository assentos;

    public JdbcVendaRepository(ConexaoJdbc conexao, JdbcAssentoRepository assentos) {
        this.conexao = conexao;
        this.assentos = assentos;
    }

    @Override
    public void salvar(Venda venda) {
        conexao.executarSemRetorno(() -> {
            int idVenda = inserirVenda(venda);
            venda.setId(idVenda);
            inserirIngressos(venda, idVenda);
            inserirItens(venda, idVenda);
        });
    }

    private int inserirVenda(Venda venda) {
        String sql = "INSERT INTO Venda (data_hora_venda, valor_total, status_pagamento) VALUES (?, ?, ?)";
        return conexao.comConexao("Erro ao gravar a venda", c -> {
            try (PreparedStatement st = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                st.setTimestamp(1, Timestamp.valueOf(venda.getDataHora()));
                st.setBigDecimal(2, venda.getValorTotal());
                st.setString(3, venda.getStatusPagamento());
                st.executeUpdate();
                try (ResultSet chaves = st.getGeneratedKeys()) {
                    if (!chaves.next()) {
                        throw new SQLException("Falha ao obter o ID da venda.");
                    }
                    return chaves.getInt(1);
                }
            }
        });
    }
    private void inserirIngressos(Venda venda, int idVenda) {
        if (venda.getAssentos().isEmpty()) {
            return;
        }
        String sql = "INSERT INTO Ingresso (id_sessao, id_venda, id_assento, qr_code, status) VALUES (?, ?, ?, ?, ?)";
        int idSessao = venda.getSessao().id();
        int idSala = venda.getSessao().sala();
        for (Assento assento : venda.getAssentos()) {
            int idAssento = assentos.obterIdOuCriar(idSala, assento);
            try {
                conexao.comConexao("Erro ao gravar o ingresso " + assento.codigo(), c -> {
                    try (PreparedStatement st = c.prepareStatement(sql)) {
                        st.setInt(1, idSessao);
                        st.setInt(2, idVenda);
                        st.setInt(3, idAssento);
                        st.setBytes(4, new byte[0]); 
                        st.setString(5, STATUS_INGRESSO_VENDIDO);
                        st.executeUpdate();
                        return null;
                    }
                });
            } catch (PersistenciaException e) {
                if (e.getCause() instanceof SQLIntegrityConstraintViolationException) {
                    throw new NegocioException("O assento " + assento.codigo() + " já está ocupado!");
                }
             throw e;
            }
        }
    }
    private void inserirItens(Venda venda, int idVenda) {
        String sql = "INSERT INTO Item_venda (id_venda, tipo_item, quantidade, id_produto) VALUES (?, ?, ?, ?)";
        for (ItemVenda item : venda.getItens()) {
            conexao.comConexao("Erro ao gravar o item " + item.produto().nome(), c -> {
                try (PreparedStatement st = c.prepareStatement(sql)) {
                    st.setInt(1, idVenda);
                    st.setString(2, "Lanche - " + item.produto().nome());
                    st.setInt(3, item.quantidade());
                    st.setInt(4, item.produto().id());
                    st.executeUpdate();
                    return null;
                }
            });
        }
    }
    @Override
    public List<ResumoVenda> listarResumos() {
        String sqlVendas = "SELECT idvenda, data_hora_venda, valor_total, status_pagamento FROM Venda "
            + "ORDER BY data_hora_venda DESC, idvenda DESC";
        String sqlIngressos = "SELECT i.id_venda, f.titulo, s.data_hora, s.id_sala, a.fila, a.numero_assento "
            + "FROM Ingresso i "
            + "INNER JOIN Sessao s ON i.id_sessao = s.idsessao "
            + "INNER JOIN Filme f ON s.id_filme = f.idFilme "
            + "INNER JOIN Assento a ON i.id_assento = a.idAssento "
            + "ORDER BY i.id_venda, a.fila, a.numero_assento";

        return conexao.comConexao("Erro ao listar as vendas", c -> {
            Map<Integer, DetalhesIngressos> ingressosPorVenda = new LinkedHashMap<>();
            try (PreparedStatement st = c.prepareStatement(sqlIngressos); ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    DetalhesIngressos d = ingressosPorVenda.computeIfAbsent(rs.getInt("id_venda"),
                        k -> new DetalhesIngressos());
                    if (d.titulo == null) {
                        d.titulo = rs.getString("titulo");
                        d.horario = JdbcSessaoRepository.lerDataHora(rs.getString("data_hora")).toLocalTime();
                        d.sala = rs.getInt("id_sala");
                    }
                    d.assentos.add(Assento.parse(rs.getString("fila") + rs.getInt("numero_assento")));
                }
            }
            List<ResumoVenda> resumos = new ArrayList<>();
            try (PreparedStatement st = c.prepareStatement(sqlVendas); ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    DetalhesIngressos d = ingressosPorVenda.getOrDefault(rs.getInt("idvenda"),
                        new DetalhesIngressos());
                    LocalDateTime dataHora = rs.getTimestamp("data_hora_venda").toLocalDateTime();
                    resumos.add(new ResumoVenda(dataHora, d.titulo, d.horario, d.titulo == null ? null : d.sala,
                        d.assentos, rs.getBigDecimal("valor_total"), rs.getString("status_pagamento")));
                }
            }
            return resumos;
        });
    }
    private static final class DetalhesIngressos {
        String titulo;
        LocalTime horario;
        int sala;
        final List<Assento> assentos = new ArrayList<>();
    }
}
