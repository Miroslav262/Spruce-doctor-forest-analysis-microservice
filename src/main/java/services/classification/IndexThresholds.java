package services.classification;

public record IndexThresholds(
        double healthyMin,
        double earlyStressMin,
        double moderateDeclineMin
) {

    public IndexThresholds {
        if (!Double.isFinite(healthyMin) ||
                !Double.isFinite(earlyStressMin) ||
                !Double.isFinite(moderateDeclineMin) ||
                healthyMin <= earlyStressMin ||
                earlyStressMin <= moderateDeclineMin) {

            throw new IllegalArgumentException(
                    "Invalid index thresholds"
            );
        }
    }

    public int classify(double value) {

        if (value > healthyMin) {
            return 0;
        }

        if (value >= earlyStressMin) {
            return 1;
        }

        if (value >= moderateDeclineMin) {
            return 2;
        }

        return 3;
    }
}