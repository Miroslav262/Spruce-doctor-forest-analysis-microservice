package presentation.commands;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import presentation.routing.IApiRouter;
import services.analysis.IForestAnalysisService;
import models.ForestAnalysisTask;

import java.util.Map;
import java.util.UUID;

public class StartForestAnalysisCommand implements ICommand {

    private final IForestAnalysisService forestAnalysisService;

    public StartForestAnalysisCommand(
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

        String sourceAnalysisIdValue = parameters.get("id");

        if (sourceAnalysisIdValue == null
                || sourceAnalysisIdValue.isBlank()) {

            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    "INVALID_PARAMETER",
                    "Source analysis ID is required"
            );

            return;
        }

        UUID sourceAnalysisId;

        try {
            sourceAnalysisId = UUID.fromString(
                    sourceAnalysisIdValue
            );

        } catch (IllegalArgumentException e) {

            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    "INVALID_UUID",
                    "Source analysis ID must be a valid UUID"
            );

            return;
        }

        ForestAnalysisTask task =
                forestAnalysisService.startAnalysis(sourceAnalysisId);

        String json = """
                {
                    "id": "%s",
                    "sourceAnalysisId": "%s",
                    "status": "%s",
                    "createdAt": "%s",
                    "updatedAt": "%s"
                }
                """.formatted(
                task.id(),
                task.sourceAnalysisId(),
                task.status().name(),
                task.createdAt(),
                task.updatedAt()
        );

        CommandResponse.sendJson(
                response,
                HttpServletResponse.SC_ACCEPTED,
                json
        );
    }
}