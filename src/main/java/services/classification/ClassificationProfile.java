package services.classification;

import configuration.Configurator;

import java.util.Map;

public record ClassificationProfile(
        Map<IndexType, Double> weights,
        Map<IndexType, IndexThresholds> thresholds
)
{

    public ClassificationProfile {

        if (weights == null || thresholds == null ||
                weights.isEmpty() ||
                !weights.keySet().equals(thresholds.keySet())) {

            throw new IllegalArgumentException(
                    "Weights and thresholds must contain the same indexes"
            );
        }

        for (Map.Entry<IndexType, Double> entry : weights.entrySet()) {

            Double weight = entry.getValue();

            if (entry.getKey() == null ||
                    weight == null ||
                    !Double.isFinite(weight) ||
                    weight <= 0) {

                throw new IllegalArgumentException(
                        "Invalid index weight"
                );
            }
        }

        weights = Map.copyOf(weights);
        thresholds = Map.copyOf(thresholds);
    }

    public static ClassificationProfile defaultProfile(Configurator configurator) {

        return new ClassificationProfile(

                Map.of(
                        IndexType.NDVI, 0.5,
                        IndexType.NDMI, 0.5
                ),

                Map.of(
                        IndexType.NDVI,
                        new IndexThresholds(configurator.NDVI_HEALTHY_MIN, configurator.NDVI_EARLY_STRESS_MIN, configurator.NDVI_MODERATE_DECLINE_MIN),

                        IndexType.NDMI,
                        new IndexThresholds(configurator.NDMI_HEALTHY_MIN, configurator.NDMI_EARLY_STRESS_MIN, configurator.NDMI_MODERATE_DECLINE_MIN)
                )
        );
    }
}