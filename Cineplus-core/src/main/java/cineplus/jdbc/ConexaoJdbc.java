package cineplus.jdbc;

import cineplus.config.ConnectionFactory;
import cineplus.exception.PersistenciaException;
import cineplus.repository.TransacaoManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;

public class ConexaoJdbc implements TransacaoManager {

    @FunctionalInterface
    public interface OperacaoSql<T> {
        T executar(Connection conexao) throws SQLException;
    }

    private final ConnectionFactory fabrica;
    private final ThreadLocal<Connection> transacaoAtual = new ThreadLocal<>();

    public ConexaoJdbc(ConnectionFactory fabrica) {
        this.fabrica = fabrica;
    }
    public <T> T comConexao(String mensagemDeErro, OperacaoSql<T> operacao) {
        Connection emTransacao = transacaoAtual.get();
        try {
            if (emTransacao != null) {
                return operacao.executar(emTransacao);
            }
            try (Connection conexao = fabrica.criar()) {
                return operacao.executar(conexao);
            }
        } catch (SQLException e) {
            throw new PersistenciaException(mensagemDeErro, e);
        }
    }
    @Override
    public <T> T executar(Supplier<T> operacao) {
        if (transacaoAtual.get() != null) {
            return operacao.get();
        }
        try (Connection conexao = fabrica.criar()) {
            conexao.setAutoCommit(false);
            transacaoAtual.set(conexao);
            try {
                T resultado = operacao.get();
                conexao.commit();
                return resultado;
            } catch (RuntimeException e) {
                desfazer(conexao);
                throw e;
            } catch (SQLException e) {
                desfazer(conexao);
                throw new PersistenciaException("Erro ao confirmar a transaão", e);
            } finally {
                transacaoAtual.remove();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao abrir ou fechar a conexão com o banco", e);
        }
    }
    private static void desfazer(Connection conexao) {
        try {
            conexao.rollback();
        } catch (SQLException ignorada) {
        }
    }
}
