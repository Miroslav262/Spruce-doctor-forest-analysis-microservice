package classes;

import com.fasterxml.jackson.databind.ObjectMapper;
import configuration.Configurator;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import presentation.commands.*;
import presentation.routing.ApiRouter;
import presentation.routing.IApiRouter;
import services.analysis.ForestAnalysisService;
import services.analysis.IForestAnalysisService;
import services.raster.GdalRuntime;
import services.source.AnalysisDataClient;
import services.source.IAnalysisDataClient;

@WebListener
public class AppInitListener implements ServletContextListener {

    private IApplicationFactory app;

    @Override
    public void contextInitialized(ServletContextEvent sce) {

        System.out.println(
                "========== APP INITIALIZATION STARTED =========="
        );

        try {
            GdalRuntime.initialize();

            app = new ApplicationFactory();


            app.addSingleton(Configurator.class, new Configurator());
            app.addSingleton(ObjectMapper.class, new ObjectMapper());

            //Services
            app.addSingleton(IAnalysisDataClient.class,
                    new AnalysisDataClient(
                            app.get(Configurator.class),
                            app.get(ObjectMapper.class))
            );

            app.addSingleton(IForestAnalysisService.class,
                    new ForestAnalysisService());

            // Commands
            app.addSingleton(
                    StartForestAnalysisCommand.class,
                    new StartForestAnalysisCommand(
                            app.get(IForestAnalysisService.class)
                    )
            );

            app.addSingleton(
                    GetForestAnalysisCommand.class,
                    new GetForestAnalysisCommand(
                            app.get(IForestAnalysisService.class)
                    )
            );

            app.addSingleton(
                    GetForestAnalysisResultsCommand.class,
                    new GetForestAnalysisResultsCommand(
                            app.get(IForestAnalysisService.class)
                    )
            );

            app.addSingleton(
                    GetForestAnalysisResultCommand.class,
                    new GetForestAnalysisResultCommand(
                            app.get(IForestAnalysisService.class)
                    )
            );

            app.addSingleton(
                    GetForestAnalysisArchiveCommand.class,
                    new GetForestAnalysisArchiveCommand(
                            app.get(IForestAnalysisService.class)
                    )
            );

            app.addSingleton(
                    DeleteForestAnalysisCommand.class,
                    new DeleteForestAnalysisCommand(
                            app.get(IForestAnalysisService.class)
                    )
            );

            app.addSingleton(
                    IApiRouter.class,
                    new ApiRouter()
                            .register(
                                    "POST",
                                    "/forest-analysis/{id}",
                                    app.get(StartForestAnalysisCommand.class)
                            )
                            .register(
                                    "GET",
                                    "/forest-analysis/{id}/results/archive",
                                    app.get(GetForestAnalysisArchiveCommand.class)
                            )
                            .register(
                                    "GET",
                                    "/forest-analysis/{id}/results/{name}",
                                    app.get(GetForestAnalysisResultCommand.class)
                            )
                            .register(
                                    "GET",
                                    "/forest-analysis/{id}/results",
                                    app.get(GetForestAnalysisResultsCommand.class)
                            )
                            .register(
                                    "GET",
                                    "/forest-analysis/{id}",
                                    app.get(GetForestAnalysisCommand.class)
                            )
                            .register(
                                    "DELETE",
                                    "/forest-analysis/{id}",
                                    app.get(DeleteForestAnalysisCommand.class)
                            )
            );

            ServletContext context = sce.getServletContext();

            context.setAttribute(
                    IApplicationFactory.class.getName(),
                    app
            );

            System.out.println(
                    "========== APP INITIALIZATION COMPLETED =========="
            );

        } catch (Exception e) {

            System.err.println("Application initialization error");
            e.printStackTrace();

            if (app != null) {
                try {
                    app.close();
                } catch (Exception closeException) {
                    e.addSuppressed(closeException);
                }
            }

            throw new RuntimeException(
                    "Не удалось инициализировать приложение",
                    e
            );
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {

        sce.getServletContext().removeAttribute(
                IApplicationFactory.class.getName()
        );

        if (app != null) {
            try {
                app.close();

                System.out.println(
                        "ApplicationFactory successfully closed"
                );

            } catch (Exception e) {
                System.err.println(
                        "Error closing ApplicationFactory"
                );
                e.printStackTrace();
            }
        }
    }
}