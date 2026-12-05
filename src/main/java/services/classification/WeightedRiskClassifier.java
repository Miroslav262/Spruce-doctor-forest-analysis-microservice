package services.classification;

import java.util.HashMap;
import java.util.Map;

public class WeightedRiskClassifier
        implements IForestRiskClassifier {

    private final ClassificationProfile profile;

    public WeightedRiskClassifier(
            ClassificationProfile profile
    ) {
        if (profile == null) {
            throw new IllegalArgumentException(
                    "Classification profile cannot be null"
            );
        }

        this.profile = profile;
    }

    @Override
    public ClassificationResult classify(IndexValues values) {

        if (values == null) {
            return ClassificationResult.noData();
        }

        double weightedRisk = 0.0;
        double totalWeight = 0.0;

        Map<IndexType, Integer> indexRiskLevels =
                new HashMap<>();

        for (Map.Entry<IndexType, Double> entry
                : profile.weights().entrySet()) {

            IndexType index = entry.getKey();

            Double indexValue = values.get(index);

            if (indexValue == null) {
                continue;
            }

            double weight = entry.getValue();

            IndexThresholds thresholds =
                    profile.thresholds().get(index);

            int riskLevel = thresholds.classify(indexValue);

            weightedRisk += riskLevel * weight;
            totalWeight += weight;

            indexRiskLevels.put(index, riskLevel);
        }

        if (totalWeight == 0.0) {
            return ClassificationResult.noData();
        }

        double riskScore = weightedRisk / totalWeight;

        int finalRiskLevel = (int) Math.round(riskScore);

        ForestRiskClass riskClass =
                ForestRiskClass.fromRiskLevel(finalRiskLevel);

        return new ClassificationResult(
                riskClass,
                java.util.OptionalDouble.of(riskScore),
                indexRiskLevels
        );
    }
}