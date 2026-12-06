package configuration;

public class Configurator {

    public final String MAIN_API_URL =
            System.getenv("MAIN_API_URL");

    public final String ANALYSIS_STORAGE_PATH =
            System.getenv("ANALYSIS_STORAGE_PATH");
    public final String BASE_URL =
            System.getenv("BASE_URL");

    public final double NDMI_HEALTHY_MIN = Double.parseDouble(System.getenv("NDMI_HEALTHY_MIN"));
    public final double NDMI_EARLY_STRESS_MIN = Double.parseDouble(System.getenv("NDMI_EARLY_STRESS_MIN"));
    public final double NDMI_MODERATE_DECLINE_MIN = Double.parseDouble(System.getenv("NDMI_MODERATE_DECLINE_MIN"));

    public final double NDVI_HEALTHY_MIN = Double.parseDouble(System.getenv("NDVI_HEALTHY_MIN"));
    public final double NDVI_EARLY_STRESS_MIN = Double.parseDouble(System.getenv("NDVI_EARLY_STRESS_MIN"));
    public final double NDVI_MODERATE_DECLINE_MIN = Double.parseDouble(System.getenv("NDVI_MODERATE_DECLINE_MIN"));

    public final String WORK_DIRECTORY = System.getenv("WORK_DIRECTORY");
    public final String ROOT_DIRECTORY = System.getenv("ROOT_DIRECTORY");

    public final String DB_URL = System.getenv("DB_URL");
    public final String DB_USERNAME = System.getenv("DB_USERNAME");
    public final String DB_PASSWORD = System.getenv("DB_PASSWORD");
}