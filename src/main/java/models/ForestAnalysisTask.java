package models;

import java.time.Instant;
import java.util.UUID;

public record ForestAnalysisTask(
        UUID id,
        UUID sourceAnalysisId,
        ForestAnalysisStatus status,
        Instant createdAt,
        Instant updatedAt,
        String errorMessage
) {}