package presentation.commands;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import models.ForestAnalysisResult;
import presentation.routing.IApiRouter;
import services.analysis.IForestAnalysisService;

import java.util.List;
import java.util.Map;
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

        if (forestAnalysisService.getAnalysis(analysisId).isEmpty()) {
            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "ANALYSIS_NOT_FOUND",
                    "Forest analysis task not found"
            );
            return;
        }

        List<ForestAnalysisResult> results =
                forestAnalysisService.getResults(analysisId);

        StringBuilder json = new StringBuilder("""
                {
                    "analysisId": "%s",
                    "results": [
                """.formatted(analysisId));

        for (int i = 0; i < results.size(); i++) {

            ForestAnalysisResult result = results.get(i);

            if (i > 0) {
                json.append(",");
            }

            json.append("""
                    {
                        "name": "%s",
                        "fileName": "%s",
                        "contentType": "%s",
                        "size": %d
                    }
                    """.formatted(
                    CommandResponse.escapeJson(result.name()),
                    CommandResponse.escapeJson(result.fileName()),
                    CommandResponse.escapeJson(result.contentType()),
                    result.size()
            ));
        }

        json.append("""
                    ]
                }
                """);

        CommandResponse.sendJson(
                response,
                HttpServletResponse.SC_OK,
                json.toString()
        );
    }
}