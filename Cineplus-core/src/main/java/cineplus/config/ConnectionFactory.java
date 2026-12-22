package cineplus.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConnectionFactory {

    private final String url;
    private final String usuario;
    private final String senha;

    public ConnectionFactory(Configuracao configuracao) {
        this(
            configuracao.obter("db.url", "CINEPLUS_DB_URL", "jdbc:mysql://localhost:3306/cineplus"),
            configuracao.obter("db.usuario", "CINEPLUS_DB_USUARIO", "root"),
            configuracao.obter("db.senha", "CINEPLUS_DB_SENHA", "")
        );
    }

    public ConnectionFactory(String url, String usuario, String senha) {
        this.url = url;
        this.usuario = usuario;
        this.senha = senha;
    }

    public Connection criar() throws SQLException {
        return DriverManager.getConnection(url, usuario, senha);
    }
}
