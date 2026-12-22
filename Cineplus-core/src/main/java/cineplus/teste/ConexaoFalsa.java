package cineplus.teste;

import cineplus.config.ConnectionFactory;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

public class ConexaoFalsa {

    public static final int CHAVE_GERADA = 42;

    private final List<String> eventos = new ArrayList<>();
    private int conexoesAbertas;
    private int linhasAfetadas = 1;
    private boolean falharAoPreparar;
    private boolean violarUnicidadeDoIngresso;

    public ConnectionFactory fabrica() {
        return new ConnectionFactory("jdbc:falso", "x", "x") {
            @Override
            public Connection criar() {
                conexoesAbertas++;
                return novaConexao();
            }
        };
    }
    public void setLinhasAfetadas(int linhas) {
        this.linhasAfetadas = linhas;
    }

    /** Quando true, prepareStatement lança SQLException. */
    public void setFalharAoPreparar(boolean falhar) {
        this.falharAoPreparar = falhar;
    }
    public void setViolarUnicidadeDoIngresso(boolean violar) {
        this.violarUnicidadeDoIngresso = violar;
    }
    public int conexoesAbertas() {
        return conexoesAbertas;
    }
    public List<String> eventos() {
        return eventos;
    }
    public int contar(String evento) {
        return (int) eventos.stream().filter(e -> e.equals(evento)).count();
    }
    public List<String> tabelasInseridas() {
        List<String> tabelas = new ArrayList<>();
        for (String e : eventos) {
            if (e.startsWith("SQL: INSERT INTO ")) {
                String resto = e.substring("SQL: INSERT INTO ".length());
                tabelas.add(resto.substring(0, resto.indexOf(' ')));
            }
        }
        return tabelas;
    }
    private Connection novaConexao() {
        return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Connection.class},
            (proxy, metodo, args) -> {
                switch (metodo.getName()) {
                    case "prepareStatement":
                        eventos.add("SQL: " + args[0]);
                        if (falharAoPreparar) {
                            throw new SQLException("falha simulada");
                        }
                        return novoStatement((String) args[0]);
                    case "setAutoCommit":
                        eventos.add("setAutoCommit(" + args[0] + ")");
                        return null;
                    case "commit":
                    case "rollback":
                    case "close":
                        eventos.add(metodo.getName());
                        return null;
                    default:
                        return valorPadrao(metodo.getReturnType());
                }
            });
    }

    private PreparedStatement novoStatement(String sql) {
        return (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[]{PreparedStatement.class}, (proxy, metodo, args) -> {
                String nome = metodo.getName();
                if (nome.equals("executeUpdate")) {
                    eventos.add("executeUpdate");
                    if (violarUnicidadeDoIngresso && sql.startsWith("INSERT INTO Ingresso")) {
                        throw new SQLIntegrityConstraintViolationException(
                            "Duplicate entry '7-42' for key 'uk_ingresso_sessao_assento'");
                    }
                    return linhasAfetadas;
                }
                if (nome.equals("executeQuery")) {
                    return novoResultSet(false);
                }
                if (nome.equals("getGeneratedKeys")) {
                    return novoResultSet(true);
                }
                if (nome.startsWith("set") && args != null && args.length == 2) {
                    Object valor = args[1] instanceof byte[] bytes ? "bytes[" + bytes.length + "]" : args[1];
                    eventos.add("param " + args[0] + "=" + valor);
                    return null;
                }
                return valorPadrao(metodo.getReturnType());
            });
    }

    private ResultSet novoResultSet(boolean chavesGeradas) {
        return (ResultSet) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{ResultSet.class},
            (proxy, metodo, args) -> {
                switch (metodo.getName()) {
                    case "next":
                        return chavesGeradas;
                    case "getInt":
                        return CHAVE_GERADA;
                    default:
                        return valorPadrao(metodo.getReturnType());
                }
            });
    }

    private static Object valorPadrao(Class<?> tipo) {
        if (tipo == boolean.class) {
            return false;
        }
        if (tipo == int.class) {
            return 0;
        }
        if (tipo == long.class) {
            return 0L;
        }
        return null;
    }
}
