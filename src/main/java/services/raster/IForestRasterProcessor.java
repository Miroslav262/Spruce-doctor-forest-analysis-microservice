package services.raster;

import services.classification.IndexType;

import java.nio.file.Path;
import java.util.Map;

public interface IForestRasterProcessor {

    void classify(
            Map<IndexType, Path> inputFiles,
            Path outputFile
    ) throws Exception;
}