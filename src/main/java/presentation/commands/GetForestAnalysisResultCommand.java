package presentation.commands;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import models.ForestAnalysisResult;
import presentation.routing.IApiRouter;
import services.analysis.IForestAnalysisService;

import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class GetForestAnalysisResultCommand implements ICommand {

    private final IForestAnalysisService forestAnalysisService;

    public GetForestAnalysisResultCommand(
            IForestAnalysisService forestAnalysisService
    ) {
        this.forestAnalysisService = forestAnalysisService;
    }

    @Override
    public void execute(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws Exception {

        Map<String, String> parameters =
                IApiRouter.getPathParameters(request);

        UUID analysisId;

        try {
            analysisId = UUID.fromString(parameters.get("id"));

        } catch (Exception e) {
            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    "INVALID_UUID",
                    "Forest analysis ID must be a valid UUID"
            );
            return;
        }

        String name = parameters.get("name");

        if (name == null || name.isBlank()) {
            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    "INVALID_PARAMETER",
                    "Result name is required"
            );
            return;
        }

        if (forestAnalysisService.getAnalysis(analysisId).isEmpty()) {
            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "ANALYSIS_NOT_FOUND",
                    "Forest analysis task not found"
            );
            return;
        }

        Optional<ForestAnalysisResult> optionalResult =
                forestAnalysisService.getResult(analysisId, name);

        if (optionalResult.isEmpty()) {
            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "RESULT_NOT_FOUND",
                    "Requested result not found"
            );
            return;
        }

        ForestAnalysisResult result = optionalResult.get();

        Optional<InputStream> optionalStream =
                forestAnalysisService.openResult(analysisId, name);

        if (optionalStream.isEmpty()) {
            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "RESULT_FILE_NOT_FOUND",
                    "Result file not found"
            );
            return;
        }

        try (InputStream input = optionalStream.get()) {

            CommandResponse.sendFile(
                    response,
                    input,
                    result.fileName(),
                    result.contentType(),
                    result.size()
            );
        }
    }
}