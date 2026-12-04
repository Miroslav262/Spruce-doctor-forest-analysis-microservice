package presentation.commands;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import presentation.routing.IApiRouter;
import services.analysis.IForestAnalysisService;
import models.ForestAnalysisTask;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class GetForestAnalysisCommand implements ICommand {

    private final IForestAnalysisService forestAnalysisService;

    public GetForestAnalysisCommand(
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

        String analysisIdValue = parameters.get("id");

        if (analysisIdValue == null || analysisIdValue.isBlank()) {

            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    "INVALID_PARAMETER",
                    "Forest analysis ID is required"
            );

            return;
        }

        UUID analysisId;

        try {
            analysisId = UUID.fromString(analysisIdValue);

        } catch (IllegalArgumentException e) {

            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    "INVALID_UUID",
                    "Forest analysis ID must be a valid UUID"
            );

            return;
        }

        Optional<ForestAnalysisTask> optionalTask =
                forestAnalysisService.getAnalysis(analysisId);

        if (optionalTask.isEmpty()) {

            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "ANALYSIS_NOT_FOUND",
                    "Forest analysis task not found"
            );

            return;
        }

        ForestAnalysisTask task = optionalTask.get();

        String json = """
                {
                    "id": "%s",
                    "sourceAnalysisId": "%s",
                    "status": "%s",
                    "createdAt": "%s",
                    "updatedAt": "%s",
                    "errorMessage": %s
                }
                """.formatted(
                task.id(),
                task.sourceAnalysisId(),
                task.status().name(),
                task.createdAt(),
                task.updatedAt(),
                task.errorMessage() == null
                        ? "null"
                        : "\"" + CommandResponse.escapeJson(
                        task.errorMessage()
                ) + "\""
        );

        CommandResponse.sendJson(
                response,
                HttpServletResponse.SC_OK,
                json
        );
    }
}