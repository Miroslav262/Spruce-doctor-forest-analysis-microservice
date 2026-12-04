package services.source;

public class SourceApiException extends Exception {

    private final int statusCode;
    private final String errorCode;

    public SourceApiException(
            int statusCode,
            String errorCode,
            String message
    ) {
        super(message);
        this.statusCode = statusCode;
        this.errorCode = errorCode;
    }

    public SourceApiException(
            int statusCode,
            String errorCode,
            String message,
            Throwable cause
    ) {
        super(message, cause);
        this.statusCode = statusCode;
        this.errorCode = errorCode;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}