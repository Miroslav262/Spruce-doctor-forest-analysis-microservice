package services.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import configuration.Configurator;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class AnalysisDataClient implements IAnalysisDataClient {

    private static final String API_PREFIX = "/api/analysis";

    private static final Duration CONNECT_TIMEOUT =
            Duration.ofSeconds(10);

    private static final Duration REQUEST_TIMEOUT =
            Duration.ofSeconds(30);

    private static final Duration DOWNLOAD_TIMEOUT =
            Duration.ofMinutes(5);

    private static final Set<String> ALLOWED_INDEXES = Set.of(
            "NDVI",
            "NDMI",
            "PRI",
            "CIrededge"
    );

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public AnalysisDataClient(
            Configurator configurator,
            ObjectMapper objectMapper
    ) {

        this.baseUrl = configurator.BASE_URL.replaceAll("/+$", "");
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
    }

    @Override
    public SourceAnalysisTask getAnalysis(UUID analysisId)
            throws SourceApiException {

        validateAnalysisId(analysisId);

        String path = API_PREFIX + "/" + analysisId;

        JsonNode response = getJson(path);

        JsonNode statusNode = response.get("status");

        if (statusNode == null || statusNode.isNull()) {
            throw invalidResponse(
                    "Source API response does not contain analysis status"
            );
        }

        String status = statusNode.asText();
        String errorMessage = getNullableText(
                response,
                "errorMessage"
        );

        return new SourceAnalysisTask(
                status,
                errorMessage
        );
    }

    @Override
    public List<SourceAnalysisResult> getResults(UUID analysisId)
            throws SourceApiException {

        validateAnalysisId(analysisId);

        String path = API_PREFIX
                + "/" + analysisId
                + "/results";

        JsonNode response = getJson(path);

        if (!response.isArray()) {
            throw invalidResponse(
                    "Source API results response must be a JSON array"
            );
        }

        List<SourceAnalysisResult> results = new ArrayList<>();

        for (JsonNode node : response) {
            results.add(parseResult(node));
        }

        return results;
    }

    @Override
    public InputStream downloadResult(
            UUID analysisId,
            String indexName
    ) throws SourceApiException {

        validateAnalysisId(analysisId);
        validateIndexName(indexName);

        String path = API_PREFIX
                + "/" + analysisId
                + "/results/" + indexName;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(buildUri(path))
                .timeout(DOWNLOAD_TIMEOUT)
                .header("Accept", "image/tiff")
                .GET()
                .build();

        HttpResponse<InputStream> response;

        try {
            response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofInputStream()
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new SourceApiException(
                    -1,
                    "REQUEST_INTERRUPTED",
                    "Request to Source API was interrupted",
                    exception
            );
        } catch (IOException exception) {
            throw new SourceApiException(
                    -1,
                    "CONNECTION_ERROR",
                    "Failed to download result from Source API",
                    exception
            );
        }

        if (response.statusCode() != 200) {
            try (InputStream body = response.body()) {
                String errorBody = new String(
                        body.readAllBytes(),
                        StandardCharsets.UTF_8
                );

                throw createHttpException(
                        response.statusCode(),
                        errorBody
                );
            } catch (IOException exception) {
                throw new SourceApiException(
                        response.statusCode(),
                        "RESPONSE_READ_ERROR",
                        "Failed to read error response from Source API",
                        exception
                );
            }
        }

        return response.body();
    }

    private JsonNode getJson(String path)
            throws SourceApiException {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(buildUri(path))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response;

        try {
            response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(
                            StandardCharsets.UTF_8
                    )
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new SourceApiException(
                    -1,
                    "REQUEST_INTERRUPTED",
                    "Request to Source API was interrupted",
                    exception
            );
        } catch (IOException exception) {
            throw new SourceApiException(
                    -1,
                    "CONNECTION_ERROR",
                    "Failed to connect to Source API",
                    exception
            );
        }

        if (response.statusCode() != 200) {
            throw createHttpException(
                    response.statusCode(),
                    response.body()
            );
        }

        try {
            return objectMapper.readTree(response.body());
        } catch (IOException exception) {
            throw new SourceApiException(
                    200,
                    "INVALID_RESPONSE",
                    "Source API returned invalid JSON",
                    exception
            );
        }
    }

    private SourceAnalysisResult parseResult(JsonNode node)
            throws SourceApiException {

        if (!node.isObject()) {
            throw invalidResponse(
                    "Source API returned an invalid result object"
            );
        }

        JsonNode idNode = node.get("id");
        JsonNode indexNameNode = node.get("indexName");
        JsonNode fileNameNode = node.get("fileName");
        JsonNode createdAtNode = node.get("createdAt");

        if (idNode == null || !idNode.canConvertToLong()
                || indexNameNode == null || !indexNameNode.isTextual()
                || fileNameNode == null || !fileNameNode.isTextual()) {

            throw invalidResponse(
                    "Source API result is missing required fields"
            );
        }

        Instant createdAt = null;

        if (createdAtNode != null && !createdAtNode.isNull()) {
            try {
                createdAt = Instant.parse(createdAtNode.asText());
            } catch (Exception exception) {
                throw new SourceApiException(
                        200,
                        "INVALID_RESPONSE",
                        "Source API returned an invalid result creation date",
                        exception
                );
            }
        }

        return new SourceAnalysisResult(
                idNode.asLong(),
                indexNameNode.asText(),
                fileNameNode.asText(),
                createdAt
        );
    }

    private SourceApiException createHttpException(
            int statusCode,
            String responseBody
    ) {
        String errorCode = "SOURCE_API_ERROR";
        String message = "Source API returned HTTP " + statusCode;

        try {
            JsonNode errorResponse = objectMapper.readTree(responseBody);

            if (errorResponse != null) {
                errorCode = getNullableText(
                        errorResponse,
                        "error"
                );

                String responseMessage = getNullableText(
                        errorResponse,
                        "message"
                );

                if (errorCode == null) {
                    errorCode = "SOURCE_API_ERROR";
                }

                if (responseMessage != null) {
                    message = responseMessage;
                }
            }
        } catch (Exception ignored) {
            // Если тело ответа не является JSON,
            // используем стандартное сообщение.
        }

        return new SourceApiException(
                statusCode,
                errorCode,
                message
        );
    }

    private URI buildUri(String path) {
        return URI.create(baseUrl + path);
    }

    private void validateAnalysisId(UUID analysisId) {
        if (analysisId == null) {
            throw new IllegalArgumentException(
                    "Analysis ID is required"
            );
        }
    }

    private void validateIndexName(String indexName) {
        if (indexName == null
                || !ALLOWED_INDEXES.contains(indexName)) {

            throw new IllegalArgumentException(
                    "Unsupported index name: " + indexName
            );
        }
    }

    private String getNullableText(
            JsonNode node,
            String fieldName
    ) {
        JsonNode value = node.get(fieldName);

        if (value == null || value.isNull()) {
            return null;
        }

        return value.asText();
    }

    private SourceApiException invalidResponse(String message) {
        return new SourceApiException(
                200,
                "INVALID_RESPONSE",
                message
        );
    }
}