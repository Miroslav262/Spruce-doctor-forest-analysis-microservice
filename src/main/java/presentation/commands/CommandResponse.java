package presentation.commands;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public final class CommandResponse {

    private CommandResponse() {}

    public static void sendJson(
            HttpServletResponse response,
            int status,
            String json
    ) throws IOException {

        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(json);
    }

    public static void sendError(
            HttpServletResponse response,
            int status,
            String error,
            String message
    ) throws IOException {

        sendJson(
                response,
                status,
                """
                {
                    "error": "%s",
                    "message": "%s"
                }
                """.formatted(
                        escapeJson(error),
                        escapeJson(message)
                )
        );
    }

    public static String escapeJson(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
    public static void sendFile(
            HttpServletResponse response,
            InputStream input,
            String fileName,
            String contentType,
            long size
    ) throws IOException {

        String encodedFileName = URLEncoder.encode(
                fileName,
                StandardCharsets.UTF_8
        ).replace("+", "%20");

        response.setContentType(contentType);

        response.setHeader(
                "Content-Disposition",
                "attachment; filename*=UTF-8''" + encodedFileName
        );

        response.setHeader(
                "X-Content-Type-Options",
                "nosniff"
        );

        if (size >= 0) {
            response.setContentLengthLong(size);
        }

        input.transferTo(response.getOutputStream());
    }
}