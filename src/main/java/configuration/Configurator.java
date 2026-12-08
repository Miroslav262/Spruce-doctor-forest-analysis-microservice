package configuration;

import java.awt.*;

public class Configurator {

    public final String BASE_URL = System.getenv("BASE_URL");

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

    public final Color GREEN = new Color(34, 139, 34);
    public final Color YELLOW = new Color(255, 215, 0);
    public final Color ORANGE = new Color(255, 140, 0);
    public final Color RED = new Color(220, 20, 60);

}