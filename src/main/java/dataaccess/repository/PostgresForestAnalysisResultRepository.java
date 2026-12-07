
package dataaccess.repository;

import dataaccess.connection.IDbConnectionFactory;
import models.ForestAnalysisResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.Optional;
import java.util.UUID;

public class PostgresForestAnalysisResultRepository
        implements IForestAnalysisResultRepository {

    private final IDbConnectionFactory connectionFactory;

    public PostgresForestAnalysisResultRepository(
            IDbConnectionFactory connectionFactory
    ) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public void save(
            UUID analysisId,
            ForestAnalysisResult result
    ) throws SQLException {

        if (analysisId == null || result == null) {
            throw new IllegalArgumentException(
                    "Analysis ID and result cannot be null"
            );
        }

        String sql = """
                INSERT INTO forest_analysis_results (
                    task_id,
                    file_name,
                    content_type,
                    size
                )
                VALUES (?, ?, ?, ?)
                ON CONFLICT (task_id)
                DO UPDATE SET
                    file_name = EXCLUDED.file_name,
                    content_type = EXCLUDED.content_type,
                    size = EXCLUDED.size
                """;

        try (
                Connection connection = connectionFactory.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setObject(1, analysisId);
            statement.setString(2, result.fileName());
            statement.setString(3, result.contentType());
            statement.setLong(4, result.size());

            statement.executeUpdate();
        }
    }

    @Override
    public Optional<ForestAnalysisResult> findByAnalysisId(
            UUID analysisId
    ) throws SQLException {

        if (analysisId == null) {
            throw new IllegalArgumentException(
                    "Analysis ID cannot be null"
            );
        }

        String sql = """
                SELECT file_name, content_type, size
                FROM forest_analysis_results
                WHERE task_id = ?
                """;

        try (
                Connection connection = connectionFactory.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setObject(1, analysisId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(
                            new ForestAnalysisResult(
                                    resultSet.getString("file_name"),
                                    resultSet.getString("content_type"),
                                    resultSet.getLong("size")
                            )
                    );
                }
            }
        }

        return Optional.empty();
    }

    @Override
    public void deleteByAnalysisId(
            UUID analysisId
    ) throws SQLException {

        if (analysisId == null) {
            throw new IllegalArgumentException(
                    "Analysis ID cannot be null"
            );
        }

        String sql = """
                DELETE FROM forest_analysis_results
                WHERE task_id = ?
                """;

        try (
                Connection connection = connectionFactory.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setObject(1, analysisId);
            statement.executeUpdate();
        }
    }
}
