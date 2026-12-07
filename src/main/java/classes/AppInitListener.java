package classes;

import com.fasterxml.jackson.databind.ObjectMapper;
import configuration.Configurator;
import configuration.DatabaseDataSourceFactory;
import dataaccess.connection.IDbConnectionFactory;
import dataaccess.connection.PostgresConnectionFactory;
import dataaccess.repository.IForestAnalysisResultRepository;
import dataaccess.repository.IForestAnalysisTaskRepository;
import dataaccess.repository.PostgresForestAnalysisResultRepository;
import dataaccess.repository.PostgresForestAnalysisTaskRepository;
import dataaccess.storage.DiskForestAnalysisResultStorage;
import dataaccess.storage.IForestAnalysisResultStorage;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import presentation.commands.*;
import presentation.routing.ApiRouter;
import presentation.routing.IApiRouter;
import services.analysis.ForestAnalysisService;
import services.analysis.IForestAnalysisService;
import services.classification.ClassificationProfile;
import services.classification.WeightedRiskClassifier;
import services.raster.GdalRasterProcessor;
import services.raster.GdalRuntime;
import services.raster.IForestRasterProcessor;
import services.source.AnalysisDataClient;
import services.source.IAnalysisDataClient;

import javax.sql.DataSource;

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
            app.addSingleton(
                    DataSource.class,
                    DatabaseDataSourceFactory.create(app.get(Configurator.class))
            );

            app.addSingleton(
                    IDbConnectionFactory.class,
                    new PostgresConnectionFactory(
                            app.get(Configurator.class)
                    )
            );

            //Repositories
            app.addSingleton(IForestAnalysisResultStorage.class,
                    new DiskForestAnalysisResultStorage(app.get(Configurator.class)
                    )
            );
            app.addSingleton(IForestAnalysisTaskRepository.class,
                    new PostgresForestAnalysisTaskRepository(
                            app.get(IDbConnectionFactory.class)
                    )
            );
            app.addSingleton(IForestAnalysisResultRepository.class,
                    new PostgresForestAnalysisResultRepository(
                            app.get(IDbConnectionFactory.class)
                    )
            );
            //Services
            app.addSingleton(IForestRasterProcessor.class,
                    new GdalRasterProcessor(
                            new WeightedRiskClassifier(
                                    ClassificationProfile.defaultProfile(app.get(Configurator.class))
                            )
                    )
            );
            app.addSingleton(IAnalysisDataClient.class,
                    new AnalysisDataClient(
                            app.get(Configurator.class),
                            app.get(ObjectMapper.class))
            );
            app.addSingleton(IForestAnalysisService.class,
                    new ForestAnalysisService(
                            app.get(IAnalysisDataClient.class),
                            app.get(IForestAnalysisTaskRepository.class),
                            app.get(IForestAnalysisResultRepository.class),
                            app.get(IForestAnalysisResultStorage.class),
                            app.get(IForestRasterProcessor.class),
                            app.get(Configurator.class)
                    )
            );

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
                    GetForestAnalysesCommand.class,
                    new GetForestAnalysesCommand(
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
                            .register(
                                    "GET",
                                    "/forest-analysis",
                                    app.get(GetForestAnalysesCommand.class)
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