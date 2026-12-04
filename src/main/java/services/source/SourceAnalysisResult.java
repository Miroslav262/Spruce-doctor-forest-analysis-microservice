package services.source;

import java.time.Instant;

public record SourceAnalysisResult(
        long id,
        String indexName,
        String fileName,
        Instant createdAt
) {}