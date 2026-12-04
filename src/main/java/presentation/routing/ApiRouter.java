package presentation.routing;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import presentation.commands.ICommand;

import java.io.IOException;
import java.util.*;

public class ApiRouter implements IApiRouter{

    public static final String PATH_PARAMETERS_ATTRIBUTE =
            ApiRouter.class.getName() + ".PATH_PARAMETERS";

    private final List<Route> routes = new ArrayList<>();

    public ApiRouter register(
            String method,
            String path,
            ICommand command
    ) {
        if (method == null || path == null || command == null) {
            throw new IllegalArgumentException(
                    "Method, path and command cannot be null"
            );
        }

        String normalizedMethod = method.toUpperCase(Locale.ROOT);
        String normalizedPath = normalizePath(path);

        boolean alreadyExists = routes.stream()
                .anyMatch(route ->
                        route.method.equals(normalizedMethod)
                                && route.path.equals(normalizedPath)
                );

        if (alreadyExists) {
            throw new IllegalArgumentException(
                    "Route already registered: "
                            + normalizedMethod + " " + normalizedPath
            );
        }

        routes.add(new Route(
                normalizedMethod,
                normalizedPath,
                command
        ));
        return this;
    }

    public void route(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws Exception {

        String method = request.getMethod().toUpperCase(Locale.ROOT);

        String path = normalizePath(request.getPathInfo());

        boolean pathExists = false;

        for (Route route : routes) {

            Map<String, String> parameters =
                    route.match(path);

            if (parameters == null) {
                continue;
            }

            pathExists = true;

            if (!route.method.equals(method)) {
                continue;
            }

            request.setAttribute(
                    PATH_PARAMETERS_ATTRIBUTE,
                    Collections.unmodifiableMap(parameters)
            );

            route.command.execute(request, response);
            return;
        }

        if (pathExists) {
            sendError(
                    response,
                    HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                    "METHOD_NOT_ALLOWED",
                    "HTTP method is not supported for this endpoint"
            );
        } else {
            sendError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "NOT_FOUND",
                    "API endpoint not found"
            );
        }
    }

    private void sendError(
            HttpServletResponse response,
            int status,
            String error,
            String message
    ) throws IOException {

        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        if (status == HttpServletResponse.SC_METHOD_NOT_ALLOWED) {
            // Позже можно дополнить список допустимых методов.
            response.setHeader("Allow", getAllowedMethodsForPath());
        }

        response.getWriter().write(
                """
                {
                    "error": "%s",
                    "message": "%s"
                }
                """.formatted(error, message)
        );
    }

    private String getAllowedMethodsForPath() {
        return routes.stream()
                .map(route -> route.method)
                .distinct()
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
    }

    private static String normalizePath(String path) {
        if (path == null || path.isBlank()) {
            return "/";
        }

        String normalized = path.trim();

        if (!normalized.startsWith("/")) {
            normalized = "/" + normalized;
        }

        if (normalized.length() > 1 && normalized.endsWith("/")) {
            normalized = normalized.substring(
                    0,
                    normalized.length() - 1
            );
        }

        return normalized;
    }

    private static class Route {

        private final String method;
        private final String path;
        private final ICommand command;

        private final List<String> segments;

        private Route(
                String method,
                String path,
                ICommand command
        ) {
            this.method = method;
            this.path = path;
            this.command = command;

            this.segments = Arrays.stream(
                    path.substring(1).split("/")
            ).toList();
        }

        private Map<String, String> match(String requestPath) {

            List<String> requestSegments = Arrays.stream(
                    requestPath.substring(1).split("/")
            ).toList();

            if (segments.size() != requestSegments.size()) {
                return null;
            }

            Map<String, String> parameters = new HashMap<>();

            for (int i = 0; i < segments.size(); i++) {

                String routeSegment = segments.get(i);
                String requestSegment = requestSegments.get(i);

                if (routeSegment.startsWith("{")
                        && routeSegment.endsWith("}")) {

                    String parameterName = routeSegment.substring(
                            1,
                            routeSegment.length() - 1
                    );

                    if (requestSegment.isBlank()) {
                        return null;
                    }

                    parameters.put(
                            parameterName,
                            requestSegment
                    );

                } else if (!routeSegment.equals(requestSegment)) {
                    return null;
                }
            }

            return parameters;
        }
    }
}
