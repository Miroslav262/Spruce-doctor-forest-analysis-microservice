package dataaccess.storage;

import java.io.InputStream;
import java.util.Optional;
import java.util.UUID;

public interface IForestAnalysisResultStorage {

    void save(
            UUID analysisId,
            InputStream input
    ) throws Exception;

    Optional<InputStream> open(UUID analysisId)
            throws Exception;

    void delete(UUID analysisId) throws Exception;
}