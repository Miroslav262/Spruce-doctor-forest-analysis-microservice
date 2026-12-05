package services.classification;

import java.util.Map;
import java.util.OptionalDouble;

public record ClassificationResult(
        ForestRiskClass riskClass,
        OptionalDouble riskScore,
        Map<IndexType, Integer> indexRiskLevels
) {

    public ClassificationResult {
        if (riskClass == null ||
                riskScore == null ||
                indexRiskLevels == null) {

            throw new IllegalArgumentException(
                    "Classification result fields cannot be null"
            );
        }

        indexRiskLevels = Map.copyOf(indexRiskLevels);
    }

    public static ClassificationResult noData() {
        return new ClassificationResult(
                ForestRiskClass.NO_DATA,
                OptionalDouble.empty(),
                Map.of()
        );
    }
}