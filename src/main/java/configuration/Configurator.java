package configuration;

public class Configurator {

    public final String MAIN_API_URL =
            System.getenv("MAIN_API_URL");

    public final String ANALYSIS_STORAGE_PATH =
            System.getenv("ANALYSIS_STORAGE_PATH");
    public final String BASE_URL =
            System.getenv("BASE_URL");

}