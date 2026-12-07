package presentation.commands;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import services.analysis.IForestAnalysisService;
import models.ForestAnalysisTask;

import java.util.List;

public class GetForestAnalysesCommand implements ICommand {

    private final IForestAnalysisService forestAnalysisService;

    public GetForestAnalysesCommand(
            IForestAnalysisService forestAnalysisService
    ) {
        this.forestAnalysisService = forestAnalysisService;
    }

    @Override
    public void execute(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws Exception {

        List<ForestAnalysisTask> tasks =
                forestAnalysisService.getAnalyses();

        StringBuilder json = new StringBuilder("[");

        for (int i = 0; i < tasks.size(); i++) {

            ForestAnalysisTask task = tasks.get(i);

            if (i > 0) {
                json.append(",");
            }

            json.append("""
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
            ));
        }

        json.append("]");

        CommandResponse.sendJson(
                response,
                HttpServletResponse.SC_OK,
                json.toString()
        );
    }
}