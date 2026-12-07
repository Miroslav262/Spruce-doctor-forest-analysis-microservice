
package dataaccess.repository;

import models.ForestAnalysisResult;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

public interface IForestAnalysisResultRepository {

    void save(
            UUID analysisId,
            ForestAnalysisResult result
    ) throws SQLException;

    Optional<ForestAnalysisResult> findByAnalysisId(
            UUID analysisId
    ) throws SQLException;

    void deleteByAnalysisId(
            UUID analysisId
    ) throws SQLException;
}
