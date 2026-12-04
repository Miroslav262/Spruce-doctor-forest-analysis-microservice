package services.analysis;

import models.ForestAnalysisResult;
import models.ForestAnalysisTask;

import java.io.InputStream;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class ForestAnalysisService implements IForestAnalysisService {

    @Override
    public ForestAnalysisTask startAnalysis(UUID sourceAnalysisId)
            throws Exception {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public Optional<ForestAnalysisTask> getAnalysis(UUID analysisId)
            throws Exception {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public List<ForestAnalysisResult> getResults(UUID analysisId)
            throws Exception {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public Optional<ForestAnalysisResult> getResult(
            UUID analysisId,
            String name
    ) throws Exception {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public Optional<InputStream> openResult(
            UUID analysisId,
            String name
    ) throws Exception {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public Optional<InputStream> openArchive(UUID analysisId)
            throws Exception {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public boolean deleteAnalysis(UUID analysisId)
            throws Exception {
        throw new UnsupportedOperationException("Not implemented");
    }
}