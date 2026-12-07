package dataaccess.storage;

import configuration.Configurator;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;

public class DiskForestAnalysisResultStorage
        implements IForestAnalysisResultStorage {

    private static final String FILE_EXTENSION = ".geotiff";

    private final Path rootDirectory;

    public DiskForestAnalysisResultStorage(Configurator configurator) {
        this.rootDirectory = Path.of(configurator.ROOT_DIRECTORY)
                .toAbsolutePath()
                .normalize();
    }

    @Override
    public void save(
            UUID analysisId,
            InputStream input
    ) throws IOException {

        validateAnalysisId(analysisId);

        if (input == null) {
            throw new IllegalArgumentException(
                    "Input stream cannot be null"
            );
        }

        Files.createDirectories(rootDirectory);

        Path taskDirectory = getTaskDirectory(analysisId);
        Files.createDirectories(taskDirectory);

        Path targetFile = getResultFile(analysisId);

        Path temporaryFile = Files.createTempFile(
                taskDirectory,
                ".upload-",
                ".tmp"
        );

        try {
            Files.copy(
                    input,
                    temporaryFile,
                    StandardCopyOption.REPLACE_EXISTING
            );

            moveFile(temporaryFile, targetFile);

        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(temporaryFile);
            throw e;
        }
    }

    @Override
    public Optional<InputStream> open(UUID analysisId)
            throws IOException {

        validateAnalysisId(analysisId);

        Path file = getResultFile(analysisId);

        if (!Files.isRegularFile(
                file,
                LinkOption.NOFOLLOW_LINKS
        )) {
            return Optional.empty();
        }

        return Optional.of(Files.newInputStream(file));
    }

    @Override
    public void delete(UUID analysisId) throws IOException {

        validateAnalysisId(analysisId);

        Path taskDirectory = getTaskDirectory(analysisId);

        if (!Files.exists(
                taskDirectory,
                LinkOption.NOFOLLOW_LINKS
        )) {
            return;
        }

        try (var paths = Files.walk(taskDirectory)) {
            for (Path path : paths
                    .sorted(Comparator.reverseOrder())
                    .toList()) {

                Files.deleteIfExists(path);
            }
        }
    }

    private Path getTaskDirectory(UUID analysisId) {
        return rootDirectory.resolve(analysisId.toString())
                .normalize();
    }

    private Path getResultFile(UUID analysisId) {
        return getTaskDirectory(analysisId)
                .resolve(analysisId + FILE_EXTENSION)
                .normalize();
    }

    private void validateAnalysisId(UUID analysisId) {
        if (analysisId == null) {
            throw new IllegalArgumentException(
                    "Analysis ID cannot be null"
            );
        }
    }

    private void moveFile(Path source, Path target)
            throws IOException {

        try {
            Files.move(
                    source,
                    target,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
            );
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(
                    source,
                    target,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }
    }
}