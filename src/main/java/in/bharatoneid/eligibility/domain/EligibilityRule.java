package in.bharatoneid.eligibility.domain;

public record EligibilityRule(String conditionKey, boolean expectedValue, String failureCode, String message) {
}
