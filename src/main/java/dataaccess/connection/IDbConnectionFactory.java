package dataaccess.connection;

import java.sql.Connection;
import java.sql.SQLException;

public interface IDbConnectionFactory {

    Connection getConnection() throws SQLException;
}