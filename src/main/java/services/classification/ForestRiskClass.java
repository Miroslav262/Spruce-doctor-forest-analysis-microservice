package services.classification;

public enum ForestRiskClass {
    HEALTHY(0),
    EARLY_STRESS(1),
    MODERATE_DECLINE(2),
    SEVERE_DECLINE(3),
    NO_DATA(-1);

    private final int riskLevel;

    ForestRiskClass(int riskLevel) {
        this.riskLevel = riskLevel;
    }

    public int getRiskLevel() {
        return riskLevel;
    }

    public static ForestRiskClass fromRiskLevel(int level) {
        return switch (level) {
            case 0 -> HEALTHY;
            case 1 -> EARLY_STRESS;
            case 2 -> MODERATE_DECLINE;
            case 3 -> SEVERE_DECLINE;
            default -> throw new IllegalArgumentException(
                    "Unknown risk level: " + level
            );
        };
    }
}