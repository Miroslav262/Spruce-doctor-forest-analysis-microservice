package dataaccess.repository;

import models.ForestAnalysisTask;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IForestAnalysisTaskRepository {

    void save(ForestAnalysisTask task) throws SQLException;

    Optional<ForestAnalysisTask> findById(UUID id)
            throws SQLException;

    List<ForestAnalysisTask> findAll()
            throws SQLException;

    boolean deleteById(UUID id) throws SQLException;
}