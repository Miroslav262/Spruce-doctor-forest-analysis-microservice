package services.classification;

import java.util.Map;

public record IndexValues(Map<IndexType, Double> values) {

    public IndexValues {
        if (values == null) {
            throw new IllegalArgumentException(
                    "Index values cannot be null"
            );
        }

        for (Map.Entry<IndexType, Double> entry : values.entrySet()) {
            if (entry.getKey() == null ||
                    entry.getValue() == null ||
                    !Double.isFinite(entry.getValue())) {

                throw new IllegalArgumentException(
                        "Invalid index value"
                );
            }
        }

        values = Map.copyOf(values);
    }

    public Double get(IndexType index) {
        return values.get(index);
    }
}