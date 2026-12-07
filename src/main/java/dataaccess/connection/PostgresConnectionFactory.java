package dataaccess.connection;

import configuration.Configurator;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class PostgresConnectionFactory
        implements IDbConnectionFactory {

    private final String url;
    private final String username;
    private final String password;

    public PostgresConnectionFactory(Configurator config) {
        this.url = config.DB_URL;
        this.username = config.DB_USERNAME;
        this.password = config.DB_PASSWORD;
    }

    @Override
    public Connection getConnection() throws SQLException {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("PostgreSQL JDBC Driver not found", e);
        }
        return DriverManager.getConnection(url, username, password);
    }
}