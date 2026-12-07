package dataaccess.repository;

import models.ForestAnalysisResult;
import models.ForestAnalysisTask;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IForestAnalysisResultRepository {

    void save(
            UUID analysisId,
            ForestAnalysisResult result
    ) throws Exception;

    List<ForestAnalysisResult> findByAnalysisId(UUID analysisId)
            throws Exception;

    Optional<ForestAnalysisResult> findByName(UUID analysisId) throws Exception;

    void deleteByAnalysisId(UUID analysisId)
            throws Exception;
    List<ForestAnalysisTask> findAll();
}