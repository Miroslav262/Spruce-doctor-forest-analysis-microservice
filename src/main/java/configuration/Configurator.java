package configuration;

public class Configurator {

    public static final String MAIN_API_URL =
            getEnv("MAIN_API_URL", "http://web-api:8080");

    public static final String ANALYSIS_STORAGE_PATH =
            getEnv("ANALYSIS_STORAGE_PATH", "/app/analysis-results");

    private static String getEnv(String name, String defaultValue) {
        String value = System.getenv(name);

        return value != null && !value.isBlank()
                ? value
                : defaultValue;
    }
}