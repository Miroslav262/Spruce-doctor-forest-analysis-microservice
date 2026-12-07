package services.analysis;

import models.ForestAnalysisResult;
import models.ForestAnalysisTask;

import java.io.InputStream;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IForestAnalysisService {

    ForestAnalysisTask startAnalysis(UUID sourceAnalysisId)
            throws Exception;

    Optional<ForestAnalysisTask> getAnalysis(UUID analysisId)
            throws Exception;
    List<ForestAnalysisResult> getResults(UUID analysisId)
            throws Exception;

    Optional<ForestAnalysisResult> getResult(
            UUID analysisId,
            String name
    ) throws Exception;

    Optional<InputStream> openResult(
            UUID analysisId,
            String name
    ) throws Exception;

    Optional<InputStream> openArchive(UUID analysisId)
            throws Exception;

    boolean deleteAnalysis(UUID analysisId)
            throws Exception;
    List<ForestAnalysisTask> getAnalyses() throws Exception;
}