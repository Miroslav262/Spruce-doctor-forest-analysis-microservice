package dataaccess.storage;

import java.io.InputStream;
import java.util.Optional;
import java.util.UUID;

public interface IForestAnalysisResultStorage {

    void save(
            UUID analysisId,
            String fileName,
            InputStream input
    ) throws Exception;

    Optional<InputStream> open(
            UUID analysisId,
            String fileName
    ) throws Exception;

    Optional<InputStream> openArchive(UUID analysisId)
            throws Exception;

    void delete(UUID analysisId) throws Exception;
}