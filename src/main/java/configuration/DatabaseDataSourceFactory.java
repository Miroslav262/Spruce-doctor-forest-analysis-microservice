package configuration;

import org.postgresql.ds.PGSimpleDataSource;

import javax.sql.DataSource;

public final class DatabaseDataSourceFactory {

    private DatabaseDataSourceFactory() {
    }

    public static DataSource create(Configurator configurator) {

        PGSimpleDataSource dataSource = new PGSimpleDataSource();

        dataSource.setURL(configurator.DB_URL);
        dataSource.setUser(configurator.DB_USERNAME);
        dataSource.setPassword(configurator.DB_PASSWORD);

        return dataSource;
    }
}