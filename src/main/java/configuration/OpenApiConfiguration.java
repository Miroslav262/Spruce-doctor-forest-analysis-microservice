
package configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.*;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;

import java.util.List;

public final class OpenApiConfiguration {

    private OpenApiConfiguration() {
    }

    public static OpenAPI create(String contextPath) {

        OpenAPI openAPI = new OpenAPI();

        openAPI.info(new Info()
                .title("Spruce Doctor Forest Analysis API")
                .description("""
                        API микросервиса обработки результатов анализа лесных массивов.

                        Микросервис получает результаты спектрального анализа
                        из основного Spruce Doctor API и выполняет последующую
                        обработку GeoTIFF-файлов.

                        Для каждой задачи обработки формируется один итоговый
                        GeoTIFF-файл, содержащий результат классификации
                        состояния лесного массива.
                        """)
                .version("1.0.0")
        );

        openAPI.servers(List.of(
                new Server().url("/api")
        ));

        openAPI.tags(List.of(
                new Tag()
                        .name("Forest Analysis")
                        .description(
                                "Управление задачами обработки лесных данных"
                        ),

                new Tag()
                        .name("Results")
                        .description(
                                "Получение информации и файлов результатов обработки"
                        )
        ));

        openAPI.paths(createPaths());
        openAPI.components(createComponents());

        return openAPI;
    }

    private static Paths createPaths() {

        Paths paths = new Paths();

        // Запуск обработки, получение информации и удаление задачи.
        paths.addPathItem(
                "/forest-analysis/{id}",
                new PathItem()
                        .post(createStartAnalysisOperation())
                        .get(createGetAnalysisOperation())
                        .delete(createDeleteAnalysisOperation())
        );

        // Получение метаданных единственного результата.
        paths.addPathItem(
                "/forest-analysis/{id}/info",
                new PathItem()
                        .get(createGetResultInfoOperation())
        );

        // Скачивание итогового GeoTIFF.
        paths.addPathItem(
                "/forest-analysis/{id}/result",
                new PathItem()
                        .get(createGetResultOperation())
        );

        // Получение списка задач.
        paths.addPathItem(
                "/forest-analysis",
                new PathItem()
                        .get(createGetAnalysesOperation())
        );

        return paths;
    }

    private static Operation createStartAnalysisOperation() {

        return new Operation()
                .tags(List.of("Forest Analysis"))
                .summary("Запустить обработку результатов анализа")
                .description("""
                        Создаёт новую задачу обработки для уже существующей
                        задачи основного Spruce Doctor API.

                        Переданный id — идентификатор исходной задачи.
                        В ответе возвращается идентификатор новой задачи
                        forest-analysis.
                        """)
                .operationId("startForestAnalysis")
                .parameters(List.of(uuidParameter(
                        "id",
                        "Идентификатор исходной задачи анализа"
                )))
                .responses(new ApiResponses()
                        .addApiResponse("202", jsonResponse(
                                "Задача обработки принята",
                                "#/components/schemas/ForestAnalysisTask"
                        ))
                        .addApiResponse("400", errorResponse(
                                "Некорректный UUID"
                        ))
                        .addApiResponse("404", errorResponse(
                                "Исходная задача не найдена"
                        ))
                        .addApiResponse("409", errorResponse(
                                "Исходный анализ ещё не завершён"
                        ))
                        .addApiResponse("500", errorResponse(
                                "Внутренняя ошибка сервера"
                        ))
                );
    }

    private static Operation createGetAnalysisOperation() {

        return new Operation()
                .tags(List.of("Forest Analysis"))
                .summary("Получить состояние обработки")
                .description("""
                        Возвращает информацию о задаче обработки,
                        включая её статус и идентификатор исходного анализа.
                        """)
                .operationId("getForestAnalysis")
                .parameters(List.of(uuidParameter(
                        "id",
                        "Идентификатор задачи forest-analysis"
                )))
                .responses(new ApiResponses()
                        .addApiResponse("200", jsonResponse(
                                "Информация о задаче",
                                "#/components/schemas/ForestAnalysisTask"
                        ))
                        .addApiResponse("400", errorResponse(
                                "Некорректный UUID"
                        ))
                        .addApiResponse("404", errorResponse(
                                "Задача не найдена"
                        ))
                        .addApiResponse("500", errorResponse(
                                "Внутренняя ошибка сервера"
                        ))
                );
    }

    private static Operation createGetAnalysesOperation() {

        return new Operation()
                .tags(List.of("Forest Analysis"))
                .summary("Получить список всех задач обработки")
                .description("""
                        Возвращает список всех задач forest-analysis,
                        отсортированных по дате создания.
                        """)
                .operationId("getForestAnalyses")
                .responses(new ApiResponses()
                        .addApiResponse("200", new ApiResponse()
                                .description("Список задач обработки")
                                .content(new Content().addMediaType(
                                        "application/json",
                                        new MediaType().schema(
                                                new ArraySchema().items(
                                                        new Schema<>()
                                                                .$ref(
                                                                        "#/components/schemas/ForestAnalysisTask"
                                                                )
                                                )
                                        )
                                )))
                        .addApiResponse("500", errorResponse(
                                "Внутренняя ошибка сервера"
                        ))
                );
    }

    private static Operation createGetResultInfoOperation() {

        return new Operation()
                .tags(List.of("Results"))
                .summary("Получить информацию о результате обработки")
                .description("""
                        Возвращает метаданные единственного результата
                        обработки конкретной задачи.

                        Результат представлен одним GeoTIFF-файлом.
                        """)
                .operationId("getForestAnalysisResultInfo")
                .parameters(List.of(uuidParameter(
                        "id",
                        "Идентификатор задачи forest-analysis"
                )))
                .responses(new ApiResponses()
                        .addApiResponse("200", jsonResponse(
                                "Информация о результате обработки",
                                "#/components/schemas/ForestAnalysisResult"
                        ))
                        .addApiResponse("400", errorResponse(
                                "Некорректный UUID"
                        ))
                        .addApiResponse("404", errorResponse(
                                "Задача или результат не найдены"
                        ))
                        .addApiResponse("500", errorResponse(
                                "Внутренняя ошибка сервера"
                        ))
                );
    }

    private static Operation createGetResultOperation() {

        return new Operation()
                .tags(List.of("Results"))
                .summary("Скачать результат обработки")
                .description("""
                        Возвращает итоговый файл обработки
                        в формате GeoTIFF.

                        Для каждой задачи формируется один файл,
                        содержащий результат классификации состояния леса.
                        """)
                .operationId("getForestAnalysisResult")
                .parameters(List.of(uuidParameter(
                        "id",
                        "Идентификатор задачи forest-analysis"
                )))
                .responses(new ApiResponses()
                        .addApiResponse("200", new ApiResponse()
                                .description("Итоговый файл GeoTIFF")
                                .content(new Content().addMediaType(
                                        "image/tiff",
                                        new MediaType().schema(
                                                new StringSchema()
                                                        .format("binary")
                                        )
                                )))
                        .addApiResponse("400", errorResponse(
                                "Некорректный UUID"
                        ))
                        .addApiResponse("404", errorResponse(
                                "Результат не найден или ещё не готов"
                        ))
                        .addApiResponse("500", errorResponse(
                                "Внутренняя ошибка сервера"
                        ))
                );
    }

    private static Operation createDeleteAnalysisOperation() {

        return new Operation()
                .tags(List.of("Forest Analysis"))
                .summary("Удалить задачу обработки")
                .description("""
                        Удаляет задачу обработки, метаданные результата
                        и соответствующий GeoTIFF-файл.
                        """)
                .operationId("deleteForestAnalysis")
                .parameters(List.of(uuidParameter(
                        "id",
                        "Идентификатор задачи forest-analysis"
                )))
                .responses(new ApiResponses()
                        .addApiResponse("204", new ApiResponse()
                                .description(
                                        "Задача и её результаты удалены"
                                ))
                        .addApiResponse("400", errorResponse(
                                "Некорректный UUID"
                        ))
                        .addApiResponse("404", errorResponse(
                                "Задача не найдена"
                        ))
                        .addApiResponse("500", errorResponse(
                                "Внутренняя ошибка сервера"
                        ))
                );
    }

    private static Components createComponents() {

        Components components = new Components();

        components.addSchemas(
                "ForestAnalysisTask",
                new ObjectSchema()
                        .addProperty("id", new StringSchema()
                                .format("uuid")
                                .description(
                                        "Идентификатор задачи обработки"
                                ))
                        .addProperty("sourceAnalysisId", new StringSchema()
                                .format("uuid")
                                .description(
                                        "Идентификатор исходного анализа"
                                ))
                        .addProperty("status", new StringSchema()
                                ._enum(List.of(
                                        "PENDING",
                                        "PROCESSING",
                                        "COMPLETED",
                                        "FAILED"
                                ))
                                .description("Статус обработки"))
                        .addProperty("createdAt", new StringSchema()
                                .format("date-time")
                                .description("Дата создания задачи"))
                        .addProperty("updatedAt", new StringSchema()
                                .format("date-time")
                                .description("Дата последнего обновления"))
                        .addProperty("errorMessage", new StringSchema()
                                .nullable(true)
                                .description(
                                        "Описание ошибки при неудачной обработке"
                                ))
        );

        components.addSchemas(
                "ForestAnalysisResult",
                new ObjectSchema()
                        .addProperty("fileName", new StringSchema()
                                .description("Имя итогового GeoTIFF-файла"))
                        .addProperty("contentType", new StringSchema()
                                .description("MIME-тип файла"))
                        .addProperty("size", new IntegerSchema()
                                .format("int64")
                                .description("Размер файла в байтах"))
        );

        components.addSchemas(
                "Error",
                new ObjectSchema()
                        .addProperty("error", new StringSchema()
                                .description("Код ошибки"))
                        .addProperty("message", new StringSchema()
                                .description("Описание ошибки"))
        );

        return components;
    }

    private static Parameter uuidParameter(
            String name,
            String description
    ) {

        return new Parameter()
                .name(name)
                .in("path")
                .required(true)
                .description(description)
                .schema(new StringSchema().format("uuid"));
    }

    private static ApiResponse jsonResponse(
            String description,
            String schemaRef
    ) {

        return new ApiResponse()
                .description(description)
                .content(new Content().addMediaType(
                        "application/json",
                        new MediaType().schema(
                                new Schema<>().$ref(schemaRef)
                        )
                ));
    }

    private static ApiResponse errorResponse(String description) {

        return jsonResponse(
                description,
                "#/components/schemas/Error"
        );
    }
}
