package presentation.routing;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import presentation.commands.ICommand;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static presentation.routing.ApiRouter.PATH_PARAMETERS_ATTRIBUTE;

public interface IApiRouter {
    IApiRouter register(String method, String path, ICommand command);

    void route(HttpServletRequest request, HttpServletResponse response) throws Exception;

    static Map<String, String> getPathParameters(
            HttpServletRequest request
    ) {
        Object parameters = request.getAttribute(
                PATH_PARAMETERS_ATTRIBUTE
        );

        if (parameters instanceof Map<?, ?> map) {
            Map<String, String> result = new HashMap<>();

            map.forEach((key, value) -> {
                if (key instanceof String && value instanceof String) {
                    result.put((String) key, (String) value);
                }
            });

            return result;
        }

        return Collections.emptyMap();
    }
}
