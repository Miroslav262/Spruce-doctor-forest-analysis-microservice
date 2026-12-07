package presentation.commands;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import models.ForestAnalysisResult;
import presentation.routing.IApiRouter;
import services.analysis.IForestAnalysisService;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class GetForestAnalysisResultsCommand implements ICommand {

    private final IForestAnalysisService forestAnalysisService;

    public GetForestAnalysisResultsCommand(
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

        Optional<?> analysis =
                forestAnalysisService.getAnalysis(analysisId);

        if (analysis.isEmpty()) {
            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "ANALYSIS_NOT_FOUND",
                    "Forest analysis task not found"
            );
            return;
        }

        Optional<ForestAnalysisResult> optionalResult =
                forestAnalysisService.getResult(analysisId);

        if (optionalResult.isEmpty()) {
            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "RESULT_NOT_FOUND",
                    "Forest analysis result not found"
            );
            return;
        }

        ForestAnalysisResult result = optionalResult.get();

        String json = """
                {
                    "analysisId": "%s",
                    "result": {
                        "fileName": "%s",
                        "contentType": "%s",
                        "size": %d
                    }
                }
                """.formatted(
                analysisId,
                CommandResponse.escapeJson(result.fileName()),
                CommandResponse.escapeJson(result.contentType()),
                result.size()
        );

        CommandResponse.sendJson(
                response,
                HttpServletResponse.SC_OK,
                json
        );
    }
}
