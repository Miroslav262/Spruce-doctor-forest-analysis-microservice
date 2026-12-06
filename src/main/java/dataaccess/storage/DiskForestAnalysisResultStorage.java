
package dataaccess.storage;

import configuration.Configurator;

import java.io.FilterInputStream;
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
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class DiskForestAnalysisResultStorage
        implements IForestAnalysisResultStorage {

    private final Path rootDirectory;

    public DiskForestAnalysisResultStorage(Configurator configurator) {

        this.rootDirectory = Path.of(configurator.ROOT_DIRECTORY);
    }

    @Override
    public void save(
            UUID analysisId,
            String fileName,
            InputStream input
    ) throws IOException {

        validateAnalysisId(analysisId);
        validateFileName(fileName);

        if (input == null) {
            throw new IllegalArgumentException(
                    "Input stream cannot be null"
            );
        }

        Path taskDirectory = getTaskDirectory(analysisId);

        Files.createDirectories(taskDirectory);

        Path targetFile = taskDirectory.resolve(fileName);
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

        } catch (Exception e) {
            Files.deleteIfExists(temporaryFile);
            throw e;
        }
    }

    @Override
    public Optional<InputStream> open(
            UUID analysisId,
            String fileName
    ) throws IOException {

        validateAnalysisId(analysisId);
        validateFileName(fileName);

        Path file = getTaskDirectory(analysisId)
                .resolve(fileName)
                .normalize();

        if (!file.startsWith(getTaskDirectory(analysisId))) {
            throw new IllegalArgumentException(
                    "Invalid file path"
            );
        }

        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            return Optional.empty();
        }

        return Optional.of(Files.newInputStream(file));
    }

    @Override
    public Optional<InputStream> openArchive(
            UUID analysisId
    ) throws IOException {

        validateAnalysisId(analysisId);

        Path taskDirectory = getTaskDirectory(analysisId);

        if (!Files.isDirectory(taskDirectory)) {
            return Optional.empty();
        }

        Path archiveFile = Files.createTempFile(
                rootDirectory,
                "forest-" + analysisId + "-",
                ".zip"
        );

        boolean archiveCreated = false;

        try {
            try (ZipOutputStream zipOutputStream =
                         new ZipOutputStream(
                                 Files.newOutputStream(archiveFile)
                         )) {

                try (var paths = Files.walk(taskDirectory)) {
                    for (Path path : paths
                            .filter(p -> Files.isRegularFile(
                                    p,
                                    LinkOption.NOFOLLOW_LINKS
                            ))
                            .toList()) {

                        String entryName = taskDirectory
                                .relativize(path)
                                .toString()
                                .replace('\\', '/');

                        zipOutputStream.putNextEntry(
                                new ZipEntry(entryName)
                        );

                        Files.copy(path, zipOutputStream);

                        zipOutputStream.closeEntry();
                    }
                }
            }

            if (Files.size(archiveFile) == 0) {
                return Optional.empty();
            }

            archiveCreated = true;

            InputStream input = Files.newInputStream(archiveFile);

            return Optional.of(new FilterInputStream(input) {
                @Override
                public void close() throws IOException {
                    try {
                        super.close();
                    } finally {
                        Files.deleteIfExists(archiveFile);
                    }
                }
            });

        } finally {
            if (!archiveCreated) {
                Files.deleteIfExists(archiveFile);
            }
        }
    }

    @Override
    public void delete(UUID analysisId) throws IOException {
        validateAnalysisId(analysisId);

        Path taskDirectory = getTaskDirectory(analysisId);

        if (!Files.exists(taskDirectory)) {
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

    private void validateAnalysisId(UUID analysisId) {
        if (analysisId == null) {
            throw new IllegalArgumentException(
                    "Analysis ID cannot be null"
            );
        }
    }

    private void validateFileName(String fileName) {
        if (fileName == null || fileName.isBlank()
                || fileName.equals(".")
                || fileName.equals("..")
                || fileName.contains("/")
                || fileName.contains("\\")
                || fileName.contains("\0")) {

            throw new IllegalArgumentException(
                    "Invalid file name"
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
