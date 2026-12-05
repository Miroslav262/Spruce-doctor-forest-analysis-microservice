package services.classification;

public interface IForestRiskClassifier {

    ClassificationResult classify(IndexValues values);
}