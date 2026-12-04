package services.source;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;

public interface IAnalysisDataClient {

    SourceAnalysisTask getAnalysis(UUID analysisId)
            throws Exception;

    List<SourceAnalysisResult> getResults(UUID analysisId)
            throws Exception;

    InputStream downloadResult(
            UUID analysisId,
            String indexName
    ) throws Exception;
}