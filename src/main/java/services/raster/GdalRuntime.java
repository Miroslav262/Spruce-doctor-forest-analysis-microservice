package services.raster;

import io.github.maxrevdev.gdal.Gdal;
import org.gdal.gdal.gdal;

public final class GdalRuntime {

    private static boolean initialized = false;

    private GdalRuntime() {}

    public static synchronized void initialize() {

        Gdal.configureAll();

        System.out.println(
                "GDAL version: " + gdal.VersionInfo("RELEASE_NAME")
        );
        if (initialized) {
            return;
        }

        Gdal.configureAll();

        initialized = true;
    }
}