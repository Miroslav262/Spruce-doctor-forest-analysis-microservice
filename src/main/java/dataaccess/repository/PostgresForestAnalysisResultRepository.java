package dataaccess.repository;

import models.ForestAnalysisResult;
import models.ForestAnalysisStatus;
import models.ForestAnalysisTask;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class PostgresForestAnalysisResultRepository
        implements IForestAnalysisResultRepository {

    private final DataSource dataSource;

    public PostgresForestAnalysisResultRepository(DataSource dataSource) {
        if (dataSource == null) {
            throw new IllegalArgumentException(
                    "DataSource cannot be null"
            );
        }

        this.dataSource = dataSource;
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
                    name,
                    file_name,
                    content_type,
                    size
                )
                VALUES (?, ?, ?, ?, ?)
                """;

        try (
                Connection connection = dataSource.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setObject(1, analysisId);
            statement.setString(2, result.name());
            statement.setString(3, result.fileName());
            statement.setString(4, result.contentType());
            statement.setLong(5, result.size());

            statement.executeUpdate();
        }
    }

    @Override
    public List<ForestAnalysisResult> findByAnalysisId(
            UUID analysisId
    ) throws SQLException {

        if (analysisId == null) {
            throw new IllegalArgumentException(
                    "Analysis ID cannot be null"
            );
        }

        String sql = """
                SELECT name, file_name, content_type, size
                FROM forest_analysis_results
                WHERE task_id = ?
                ORDER BY created_at, id
                """;

        List<ForestAnalysisResult> results = new ArrayList<>();

        try (
                Connection connection = dataSource.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setObject(1, analysisId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    results.add(mapResult(resultSet));
                }
            }
        }

        return results;
    }

    @Override
    public Optional<ForestAnalysisResult> findByName(
            UUID analysisId,
            String name
    ) throws SQLException {

        if (analysisId == null) {
            throw new IllegalArgumentException(
                    "Analysis ID cannot be null"
            );
        }

        if (name == null || name.isBlank()) {
            return Optional.empty();
        }

        String sql = """
                SELECT name, file_name, content_type, size
                FROM forest_analysis_results
                WHERE task_id = ? AND name = ?
                """;

        try (
                Connection connection = dataSource.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setObject(1, analysisId);
            statement.setString(2, name);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapResult(resultSet));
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
                Connection connection = dataSource.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setObject(1, analysisId);
            statement.executeUpdate();
        }
    }

    private ForestAnalysisResult mapResult(
            ResultSet resultSet
    ) throws SQLException {

        return new ForestAnalysisResult(
                resultSet.getString("name"),
                resultSet.getString("file_name"),
                resultSet.getString("content_type"),
                resultSet.getLong("size")
        );
    }

    private ForestAnalysisTask mapTask(ResultSet resultSet)
            throws SQLException {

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
    @Override
    public List<ForestAnalysisTask> findAll() {

        String sql = """
            SELECT
                id,
                source_analysis_id,
                status,
                error_message,
                created_at,
                updated_at
            FROM forest_analysis_tasks
            ORDER BY created_at DESC
            """;

        List<ForestAnalysisTask> tasks = new ArrayList<>();

        try (
                Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()
        ) {
            while (resultSet.next()) {
                tasks.add(mapTask(resultSet));
            }
        }
        catch (SQLException e){
            System.out.println(e.getMessage());
        }

        return tasks;
    }
}