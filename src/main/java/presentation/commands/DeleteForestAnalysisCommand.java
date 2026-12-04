package presentation.commands;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import presentation.routing.IApiRouter;
import services.analysis.IForestAnalysisService;

import java.util.Map;
import java.util.UUID;

public class DeleteForestAnalysisCommand implements ICommand {

    private final IForestAnalysisService forestAnalysisService;

    public DeleteForestAnalysisCommand(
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

        boolean deleted =
                forestAnalysisService.deleteAnalysis(analysisId);

        if (!deleted) {
            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "ANALYSIS_NOT_FOUND",
                    "Forest analysis task not found"
            );
            return;
        }

        response.setStatus(
                HttpServletResponse.SC_NO_CONTENT
        );
    }
}