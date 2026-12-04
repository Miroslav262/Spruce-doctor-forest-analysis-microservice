package presentation.commands;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import presentation.routing.IApiRouter;
import services.analysis.IForestAnalysisService;

import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class GetForestAnalysisArchiveCommand implements ICommand {

    private final IForestAnalysisService forestAnalysisService;

    public GetForestAnalysisArchiveCommand(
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

        Optional<InputStream> optionalArchive =
                forestAnalysisService.openArchive(analysisId);

        if (optionalArchive.isEmpty()) {
            CommandResponse.sendError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "ARCHIVE_NOT_FOUND",
                    "Results archive not found"
            );
            return;
        }

        String fileName = "forest-analysis-" + analysisId + ".zip";

        try (InputStream input = optionalArchive.get()) {

            CommandResponse.sendFile(
                    response,
                    input,
                    fileName,
                    "application/zip",
                    -1
            );
        }
    }
}