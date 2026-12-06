
package dataaccess.repository;

import models.ForestAnalysisTask;
import models.ForestAnalysisStatus;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;

public class PostgresForestAnalysisTaskRepository
        implements IForestAnalysisTaskRepository {

    private final DataSource dataSource;

    public PostgresForestAnalysisTaskRepository(DataSource dataSource) {
        if (dataSource == null) {
            throw new IllegalArgumentException(
                    "DataSource cannot be null"
            );
        }

        this.dataSource = dataSource;
    }

    @Override
    public void save(ForestAnalysisTask task) throws SQLException {
        if (task == null) {
            throw new IllegalArgumentException(
                    "Forest analysis task cannot be null"
            );
        }

        String sql = """
                INSERT INTO forest_analysis_tasks (
                    id,
                    source_analysis_id,
                    status,
                    error_message,
                    created_at,
                    updated_at
                )
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (id)
                DO UPDATE SET
                    status = EXCLUDED.status,
                    error_message = EXCLUDED.error_message,
                    updated_at = EXCLUDED.updated_at
                """;

        try (
                Connection connection = dataSource.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setObject(1, task.id());
            statement.setObject(2, task.sourceAnalysisId());
            statement.setString(3, task.status().name());
            statement.setString(4, task.errorMessage());
            statement.setTimestamp(
                    5,
                    Timestamp.from(task.createdAt())
            );
            statement.setTimestamp(
                    6,
                    Timestamp.from(task.updatedAt())
            );

            statement.executeUpdate();
        }
    }

    @Override
    public Optional<ForestAnalysisTask> findById(
            UUID id
    ) throws SQLException {

        if (id == null) {
            return Optional.empty();
        }

        String sql = """
                SELECT
                    id,
                    source_analysis_id,
                    status,
                    created_at,
                    updated_at,
                    error_message
                FROM forest_analysis_tasks
                WHERE id = ?
                """;

        try (
                Connection connection = dataSource.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setObject(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapTask(resultSet));
                }
            }
        }

        return Optional.empty();
    }

    @Override
    public boolean deleteById(UUID id) throws SQLException {
        if (id == null) {
            return false;
        }

        String sql = """
                DELETE FROM forest_analysis_tasks
                WHERE id = ?
                """;

        try (
                Connection connection = dataSource.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setObject(1, id);

            return statement.executeUpdate() > 0;
        }
    }

    private ForestAnalysisTask mapTask(
            ResultSet resultSet
    ) throws SQLException {

        return new ForestAnalysisTask(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("source_analysis_id", UUID.class),
                ForestAnalysisStatus.valueOf(
                        resultSet.getString("status")
                ),
                resultSet.getTimestamp("created_at").toInstant(),
                resultSet.getTimestamp("updated_at").toInstant(),
                resultSet.getString("error_message")
        );
    }
}
