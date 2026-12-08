package services.raster;

import configuration.Configurator;
import org.gdal.gdal.*;
import org.gdal.gdalconst.gdalconstConstants;
import org.gdal.osr.SpatialReference;

import services.classification.*;

import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

public class GdalRasterProcessor implements IForestRasterProcessor{

    private static final int BLOCK_ROWS = 256;
    private static final byte NO_DATA = (byte) 255;

    private final IForestRiskClassifier classifier;
    private final Configurator configurator;

    public GdalRasterProcessor(
            IForestRiskClassifier classifier,
            Configurator configurator
    ) {
        if (classifier == null) {
            throw new IllegalArgumentException(
                    "Classifier cannot be null"
            );
        }

        this.classifier = classifier;
        this.configurator = configurator;
        GdalRuntime.initialize();
    }

    public void classify(
            Map<IndexType, Path> inputFiles,
            Path outputFile
    ) throws Exception {

        if (inputFiles == null || inputFiles.isEmpty()) {
            throw new IllegalArgumentException(
                    "Input rasters cannot be empty"
            );
        }

        if (outputFile == null) {
            throw new IllegalArgumentException(
                    "Output file cannot be null"
            );
        }

        Map<IndexType, RasterInput> inputs =
                new EnumMap<>(IndexType.class);

        Dataset outputDataset = null;

        try {

            for (Map.Entry<IndexType, Path> entry
                    : inputFiles.entrySet()) {

                RasterInput input = openRaster(entry.getValue());

                inputs.put(entry.getKey(), input);
            }

            RasterInput reference =
                    inputs.values().iterator().next();

            for (RasterInput input : inputs.values()) {
                validateSameGrid(reference.dataset(), input.dataset());
            }

            Dataset referenceDataset = reference.dataset();

            int width = referenceDataset.GetRasterXSize();
            int height = referenceDataset.GetRasterYSize();

            outputDataset = createOutput(
                    outputFile,
                    width,
                    height,
                    referenceDataset
            );

            Band outputBand = outputDataset.GetRasterBand(1);

            Map<IndexType, float[]> buffers =
                    new EnumMap<>(IndexType.class);

            for (IndexType index : inputs.keySet()) {
                buffers.put(index, new float[width * BLOCK_ROWS]);
            }

            byte[] outputBuffer = new byte[width * BLOCK_ROWS];

            for (int y = 0; y < height; y += BLOCK_ROWS) {

                int rows = Math.min(BLOCK_ROWS, height - y);

                int bufferSize = width * rows;

                Arrays.fill(outputBuffer, 0, bufferSize, NO_DATA);

                for (Map.Entry<IndexType, RasterInput> entry
                        : inputs.entrySet()) {

                    float[] buffer = buffers.get(entry.getKey());

                    Band band = entry.getValue().band();

                    int result = band.ReadRaster(
                            0,
                            y,
                            width,
                            rows,
                            buffer
                    );

                    if (result != gdalconstConstants.CE_None) {
                        throw new IOException(
                                "Failed to read raster: " + entry.getKey()
                        );
                    }
                }

                for (int i = 0; i < bufferSize; i++) {

                    Map<IndexType, Double> values =
                            new HashMap<>();

                    for (Map.Entry<IndexType, RasterInput> entry
                            : inputs.entrySet()) {

                        IndexType index = entry.getKey();

                        RasterInput input = entry.getValue();

                        float rawValue = buffers.get(index)[i];

                        if (!isValidValue(rawValue, input.noData())) {
                            continue;
                        }

                        double value =
                                rawValue * input.scale() + input.offset();

                        if (Double.isFinite(value)) {
                            values.put(index, value);
                        }
                    }

                    if (values.isEmpty()) {
                        continue;
                    }

                    IndexValues indexValues =
                            new IndexValues(values);

                    ClassificationResult result =
                            classifier.classify(indexValues);

                    if (result.riskClass() ==
                            ForestRiskClass.NO_DATA) {
                        continue;
                    }

                    outputBuffer[i] = (byte)
                            result.riskClass().getRiskLevel();
                }

                int writeResult = outputBand.WriteRaster(
                        0,
                        y,
                        width,
                        rows,
                        outputBuffer
                );

                if (writeResult != gdalconstConstants.CE_None) {
                    throw new IOException(
                            "Failed to write output raster"
                    );
                }
            }

            outputBand.FlushCache();
            outputDataset.FlushCache();

        } finally {

            if (outputDataset != null) {
                outputDataset.delete();
            }

            for (RasterInput input : inputs.values()) {
                input.dataset().delete();
            }
        }
    }

    private RasterInput openRaster(Path path) throws IOException {

        if (path == null) {
            throw new IllegalArgumentException(
                    "Raster path cannot be null"
            );
        }

        Dataset dataset = gdal.Open(
                path.toAbsolutePath().toString(),
                gdalconstConstants.GA_ReadOnly
        );

        if (dataset == null) {
            throw new IOException(
                    "Cannot open raster: " + path
            );
        }

        if (dataset.GetRasterCount() < 1) {
            dataset.delete();

            throw new IOException(
                    "Raster has no bands: " + path
            );
        }

        Band band = dataset.GetRasterBand(1);

        if (band == null) {
            dataset.delete();

            throw new IOException(
                    "Cannot read first raster band: " + path
            );
        }

        Double[] noDataValue = new Double[1];
        Double[] scaleValue = new Double[1];
        Double[] offsetValue = new Double[1];

        band.GetNoDataValue(noDataValue);
        band.GetScale(scaleValue);
        band.GetOffset(offsetValue);

        Double noData = noDataValue[0];

        double scale = scaleValue[0] != null
                ? scaleValue[0]
                : 1.0;

        double offset = offsetValue[0] != null
                ? offsetValue[0]
                : 0.0;

        return new RasterInput(
                dataset,
                band,
                noData,
                scale,
                offset
        );
    }

    private Dataset createOutput(
            Path outputFile,
            int width,
            int height,
            Dataset reference
    ) throws IOException {

        Driver driver = gdal.GetDriverByName("GTiff");

        if (driver == null) {
            throw new IOException(
                    "GDAL GTiff driver is unavailable"
            );
        }

        String[] options = {
                "COMPRESS=LZW",
                "TILED=YES",
                "BIGTIFF=IF_SAFER"
        };

        Dataset output = driver.Create(
                outputFile.toAbsolutePath().toString(),
                width,
                height,
                1,
                gdalconstConstants.GDT_Byte,
                options
        );

        if (output == null) {
            throw new IOException(
                    "Cannot create output GeoTIFF: " + outputFile
            );
        }

        output.SetGeoTransform(reference.GetGeoTransform());
        output.SetProjection(reference.GetProjectionRef());

        Band outputBand = output.GetRasterBand(1);

        if (outputBand == null) {
            output.delete();
            throw new IOException("Cannot get output raster band");
        }

        outputBand.SetNoDataValue(NO_DATA);

        applyColorTable(outputBand);

        return output;
    }

    private void validateSameGrid(
            Dataset reference,
            Dataset candidate
    ) throws IOException {

        if (reference.GetRasterXSize() !=
                candidate.GetRasterXSize() ||
                reference.GetRasterYSize() !=
                        candidate.GetRasterYSize()) {

            throw new IOException(
                    "Raster dimensions do not match"
            );
        }

        double[] referenceTransform =
                reference.GetGeoTransform();

        double[] candidateTransform =
                candidate.GetGeoTransform();

        if (referenceTransform == null ||
                candidateTransform == null ||
                referenceTransform.length != 6 ||
                candidateTransform.length != 6) {

            throw new IOException(
                    "Invalid raster geotransform"
            );
        }

        for (int i = 0; i < 6; i++) {

            if (Math.abs(
                    referenceTransform[i] - candidateTransform[i]
            ) > 1e-9) {

                throw new IOException(
                        "Raster geotransforms do not match"
                );
            }
        }

        if (!sameProjection(
                reference.GetProjectionRef(),
                candidate.GetProjectionRef()
        )) {

            throw new IOException(
                    "Raster coordinate systems do not match"
            );
        }
    }

    private boolean sameProjection(
            String firstWkt,
            String secondWkt
    ) {

        if (firstWkt == null || secondWkt == null ||
                firstWkt.isBlank() || secondWkt.isBlank()) {
            return false;
        }

        if (firstWkt.equals(secondWkt)) {
            return true;
        }

        SpatialReference first = new SpatialReference();
        SpatialReference second = new SpatialReference();

        try {

            first.ImportFromWkt(firstWkt);
            second.ImportFromWkt(secondWkt);

            return first.IsSame(second) != 0;

        } finally {

            first.delete();
            second.delete();
        }
    }

    private boolean isValidValue(
            float value,
            Double noData
    ) {

        if (!Float.isFinite(value)) {
            return false;
        }

        return noData == null ||
                Double.compare(value, noData) != 0;
    }

    private void applyColorTable(Band band) throws IOException {
        ColorTable colorTable = new ColorTable(gdalconstConstants.GPI_RGB);

        try {
            colorTable.SetColorEntry(0, configurator.GREEN);
            colorTable.SetColorEntry(1, configurator.YELLOW);
            colorTable.SetColorEntry(2, configurator.ORANGE);
            colorTable.SetColorEntry(3, configurator.RED);

            int result = band.SetRasterColorTable(colorTable);

            if (result != gdalconstConstants.CE_None) {
                throw new IOException("Failed to set raster color table");
            }

            result = band.SetRasterColorInterpretation(
                    gdalconstConstants.GCI_PaletteIndex
            );

            if (result != gdalconstConstants.CE_None) {
                throw new IOException("Failed to set raster color interpretation");
            }
        } finally {
            colorTable.delete();
        }
    }

    private record RasterInput(
            Dataset dataset,
            Band band,
            Double noData,
            double scale,
            double offset
    ) {}
}