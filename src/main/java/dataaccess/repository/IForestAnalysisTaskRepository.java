package dataaccess.repository;

import models.ForestAnalysisTask;

import java.util.Optional;
import java.util.UUID;

public interface IForestAnalysisTaskRepository {

    void save(ForestAnalysisTask task) throws Exception;

    Optional<ForestAnalysisTask> findById(UUID id)
            throws Exception;

    boolean deleteById(UUID id) throws Exception;
}