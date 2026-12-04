package presentation;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(
        name = "SwaggerUiServlet",
        urlPatterns = "/api/docs"
)
public class SwaggerUiServlet extends HttpServlet {

    private static final String SWAGGER_UI_VERSION = "5.17.14";

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        String contextPath = request.getContextPath();

        String swaggerResources = contextPath
                + "/webjars/swagger-ui/"
                + SWAGGER_UI_VERSION;

        String openApiUrl = contextPath + "/api/docs.json";

        response.setContentType("text/html");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write("""
                <!DOCTYPE html>
                <html lang="ru">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">

                    <title>Spruce Doctor Forest Analysis API</title>

                    <link rel="stylesheet"
                          href="%s/swagger-ui.css">
                </head>

                <body>
                    <div id="swagger-ui"></div>

                    <script src="%s/swagger-ui-bundle.js"></script>
                    <script src="%s/swagger-ui-standalone-preset.js"></script>

                    <script>
                        window.onload = function() {
                            SwaggerUIBundle({
                                url: "%s",
                                dom_id: "#swagger-ui",
                                deepLinking: true,
                                presets: [
                                    SwaggerUIBundle.presets.apis,
                                    SwaggerUIStandalonePreset
                                ],
                                layout: "StandaloneLayout"
                            });
                        };
                    </script>
                </body>
                </html>
                """.formatted(
                swaggerResources,
                swaggerResources,
                swaggerResources,
                openApiUrl
        ));
    }
}