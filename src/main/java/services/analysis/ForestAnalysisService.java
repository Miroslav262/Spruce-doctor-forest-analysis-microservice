
package services.analysis;

import configuration.Configurator;
import dataaccess.repository.IForestAnalysisTaskRepository;
import dataaccess.repository.IForestAnalysisResultRepository;
import dataaccess.storage.IForestAnalysisResultStorage;

import models.ForestAnalysisResult;
import models.ForestAnalysisTask;
import models.ForestAnalysisStatus;

import services.source.IAnalysisDataClient;
import services.source.SourceAnalysisTask;
import services.source.SourceAnalysisResult;

import services.raster.IForestRasterProcessor;
import services.classification.IndexType;

import java.io.InputStream;
import java.io.IOException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import java.time.Instant;

import java.util.*;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.stream.Stream;

public class ForestAnalysisService
        implements IForestAnalysisService {

    private static final String SOURCE_COMPLETED = "COMPLETED";

    private static final String RESULT_NAME = "risk-map";
    private static final String RESULT_CONTENT_TYPE = "image/tiff";

    private final IAnalysisDataClient analysisDataClient;

    private final IForestAnalysisTaskRepository taskRepository;

    private final IForestAnalysisResultRepository resultRepository;

    private final IForestAnalysisResultStorage resultStorage;

    private final IForestRasterProcessor rasterProcessor;

    private final Path workDirectory;

    private final Executor executor = Executors.newFixedThreadPool(2);
    private final Configurator configurator;

    public ForestAnalysisService(
            IAnalysisDataClient analysisDataClient,
            IForestAnalysisTaskRepository taskRepository,
            IForestAnalysisResultRepository resultRepository,
            IForestAnalysisResultStorage resultStorage,
            IForestRasterProcessor rasterProcessor,
            Configurator configurator
    )
    {
        if (analysisDataClient == null ||
                taskRepository == null ||
                resultRepository == null ||
                resultStorage == null ||
                rasterProcessor == null ||
                configurator == null) {
            throw new IllegalArgumentException(
                    "ForestAnalysisService dependencies cannot be null"
            );
        }
        this.configurator = configurator;
        this.analysisDataClient = analysisDataClient;
        this.taskRepository = taskRepository;
        this.resultRepository = resultRepository;
        this.resultStorage = resultStorage;
        this.rasterProcessor = rasterProcessor;
        this.workDirectory = Path.of(this.configurator.WORK_DIRECTORY);

    }
    @Override
    public ForestAnalysisTask startAnalysis(UUID sourceAnalysisId)
            throws Exception {

        if (sourceAnalysisId == null) {
            throw new IllegalArgumentException(
                    "Source analysis ID cannot be null"
            );
        }

        SourceAnalysisTask sourceTask =
                analysisDataClient.getAnalysis(sourceAnalysisId);

        if (sourceTask == null) {
            throw new NoSuchElementException(
                    "Source analysis not found: " + sourceAnalysisId
            );
        }

        if (!SOURCE_COMPLETED.equalsIgnoreCase(sourceTask.status())) {

            String message = "Source analysis is not completed. Status: "
                    + sourceTask.status();

            if (sourceTask.errorMessage() != null) {
                message += ". Error: " + sourceTask.errorMessage();
            }

            throw new IllegalStateException(message);
        }

        List<SourceAnalysisResult> sourceResults =
                analysisDataClient.getResults(sourceAnalysisId);

        if (sourceResults == null || sourceResults.isEmpty()) {
            throw new IllegalStateException(
                    "Source analysis has no results"
            );
        }

        Map<IndexType, SourceAnalysisResult> requiredResults =
                new EnumMap<>(IndexType.class);

        for (SourceAnalysisResult result : sourceResults) {

            if (result == null || result.indexName() == null) {
                continue;
            }

            IndexType index = getRequiredIndex(result.indexName());

            if (index == null) {
                continue;
            }

            if (requiredResults.putIfAbsent(index, result) != null) {
                throw new IllegalStateException(
                        "Duplicate source index: " + index
                );
            }
        }

        if (!requiredResults.containsKey(IndexType.NDVI) ||
                !requiredResults.containsKey(IndexType.NDMI)) {

            throw new IllegalStateException(
                    "Source analysis must contain NDVI and NDMI"
            );
        }

        Instant now = Instant.now();

        ForestAnalysisTask task = new ForestAnalysisTask(
                UUID.randomUUID(),
                sourceAnalysisId,
                ForestAnalysisStatus.PENDING,
                now,
                now,
                null
        );

        taskRepository.save(task);

        try {

            executor.execute(() -> processAnalysis(task, requiredResults));

        } catch (RejectedExecutionException exception) {

            ForestAnalysisTask failedTask = updateTask(
                    task,
                    ForestAnalysisStatus.FAILED,
                    "Failed to submit analysis: " + exception.getMessage()
            );

            taskRepository.save(failedTask);

            throw exception;
        }

        return task;
    }
    @Override
    public Optional<ForestAnalysisTask> getAnalysis(UUID analysisId)
            throws Exception {

        if (analysisId == null) {
            return Optional.empty();
        }

        return taskRepository.findById(analysisId);
    }
    @Override
    public List<ForestAnalysisResult> getResults(UUID analysisId)
            throws Exception {

        requireAnalysis(analysisId);

        return resultRepository.findByAnalysisId(analysisId);
    }

    @Override
    public Optional<ForestAnalysisResult> getResult(
            UUID analysisId,
            String name
    ) throws Exception {

        requireAnalysis(analysisId);

        if (name == null || name.isBlank()) {
            return Optional.empty();
        }

        return resultRepository.findByName(
                analysisId,
                name
        );
    }

    @Override
    public Optional<InputStream> openResult(
            UUID analysisId,
            String name
    ) throws Exception {

        ForestAnalysisTask task = requireAnalysis(analysisId);

        if (task.status() != ForestAnalysisStatus.COMPLETED) {
            return Optional.empty();
        }

        Optional<ForestAnalysisResult> result =
                getResult(analysisId, name);

        if (result.isEmpty()) {
            return Optional.empty();
        }

        return resultStorage.open(
                analysisId,
                result.get().fileName()
        );
    }
    @Override
    public Optional<InputStream> openArchive(UUID analysisId)
            throws Exception {

        ForestAnalysisTask task = requireAnalysis(analysisId);

        if (task.status() != ForestAnalysisStatus.COMPLETED) {
            return Optional.empty();
        }

        return resultStorage.openArchive(analysisId);
    }
    @Override
    public boolean deleteAnalysis(UUID analysisId)
            throws Exception {

        if (analysisId == null) {
            return false;
        }
        Optional<ForestAnalysisTask> optionalTask =
                taskRepository.findById(analysisId);

        if (optionalTask.isEmpty()) {
            return false;
        }
        ForestAnalysisTask task = optionalTask.get();

        if (task.status() == ForestAnalysisStatus.PENDING ||
                task.status() == ForestAnalysisStatus.PROCESSING) {

            return false;
        }
        resultStorage.delete(analysisId);
        resultRepository.deleteByAnalysisId(analysisId);
        return taskRepository.deleteById(analysisId);
    }

    private void processAnalysis(
            ForestAnalysisTask task,
            Map<IndexType, SourceAnalysisResult> sourceResults
    ) {

        Path taskDirectory = null;

        try {
            ForestAnalysisTask processingTask = updateTask(
                    task,
                    ForestAnalysisStatus.PROCESSING,
                    null
            );

            taskRepository.save(processingTask);
            Files.createDirectories(workDirectory);

            taskDirectory = Files.createTempDirectory(
                    workDirectory,
                    "forest-" + task.id() + "-"
            );

            Map<IndexType, Path> inputFiles =
                    new EnumMap<>(IndexType.class);

            for (Map.Entry<IndexType, SourceAnalysisResult> entry
                    : sourceResults.entrySet()) {

                IndexType index = entry.getKey();
                SourceAnalysisResult sourceResult = entry.getValue();

                Path inputFile = taskDirectory.resolve(
                        index.name().toLowerCase(Locale.ROOT) + ".geotiff"
                );

                try (InputStream input =
                             analysisDataClient.downloadResult(
                                     task.sourceAnalysisId(),
                                     sourceResult.indexName()
                             )) {

                    if (input == null) {
                        throw new IOException(
                                "Cannot download source raster: " + index
                        );
                    }

                    Files.copy(
                            input,
                            inputFile,
                            StandardCopyOption.REPLACE_EXISTING
                    );
                }

                inputFiles.put(index, inputFile);
            }

            String resultFileName = task.id() + ".geotiff";

            Path outputFile = taskDirectory.resolve(resultFileName);

            rasterProcessor.classify(
                    inputFiles,
                    outputFile
            );

            if (!Files.exists(outputFile) ||
                    Files.size(outputFile) == 0) {

                throw new IOException(
                        "Raster processor produced an empty result"
                );
            }

            long resultSize = Files.size(outputFile);

            try (InputStream input = Files.newInputStream(outputFile)) {

                resultStorage.save(
                        task.id(),
                        resultFileName,
                        input
                );
            }

            ForestAnalysisResult result = new ForestAnalysisResult(
                    RESULT_NAME,
                    resultFileName,
                    RESULT_CONTENT_TYPE,
                    resultSize
            );

            resultRepository.save(task.id(), result);

            ForestAnalysisTask completedTask = updateTask(
                    task,
                    ForestAnalysisStatus.COMPLETED,
                    null
            );

            taskRepository.save(completedTask);

        } catch (Exception exception) {

            try {
                resultStorage.delete(task.id());
            } catch (Exception cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            try {
                resultRepository.deleteByAnalysisId(task.id());
            } catch (Exception cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            try {
                ForestAnalysisTask failedTask = updateTask(
                        task,
                        ForestAnalysisStatus.FAILED,
                        exception.getMessage() != null
                                ? exception.getMessage()
                                : exception.getClass().getSimpleName()
                );

                taskRepository.save(failedTask);

            } catch (Exception persistenceException) {
                exception.addSuppressed(persistenceException);
            }

            exception.printStackTrace();

        } finally {
            if (taskDirectory != null) {
                deleteDirectory(taskDirectory);
            }
        }
    }

    private ForestAnalysisTask requireAnalysis(UUID analysisId)
            throws Exception {

        if (analysisId == null) {
            throw new IllegalArgumentException(
                    "Analysis ID cannot be null"
            );
        }

        return taskRepository.findById(analysisId)
                .orElseThrow(() -> new NoSuchElementException(
                        "Analysis not found: " + analysisId
                ));
    }

    private ForestAnalysisTask updateTask(
            ForestAnalysisTask task,
            ForestAnalysisStatus status,
            String errorMessage
    ) {

        return new ForestAnalysisTask(
                task.id(),
                task.sourceAnalysisId(),
                status,
                task.createdAt(),
                Instant.now(),
                errorMessage
        );
    }

    private IndexType getRequiredIndex(String indexName) {

        String normalized = indexName
                .replaceAll("[^a-zA-Z0-9]", "")
                .toUpperCase(Locale.ROOT);

        return switch (normalized) {
            case "NDVI" -> IndexType.NDVI;
            case "NDMI" -> IndexType.NDMI;
            default -> null;
        };
    }

    private void deleteDirectory(Path directory) {

        try (Stream<Path> paths = Files.walk(directory)) {

            paths.sorted((first, second) ->
                            second.compareTo(first))
                    .forEach(path -> {

                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException exception) {
                            exception.printStackTrace();
                        }
                    });

        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }
    @Override
    public List<ForestAnalysisTask> getAnalyses() throws Exception {
        return resultRepository.findAll();
    }
}
