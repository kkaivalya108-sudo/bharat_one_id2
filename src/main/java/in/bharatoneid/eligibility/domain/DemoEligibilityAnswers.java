package in.bharatoneid.eligibility.domain;

/** Answers describe a fictional example applicant and must not contain real personal information. */
public record DemoEligibilityAnswers(boolean currentlyEnrolled, boolean meetsDemoIncomeCondition) {

    public boolean answerFor(String conditionKey) {
        return switch (conditionKey) {
            case "currently_enrolled" -> currentlyEnrolled;
            case "meets_demo_income_condition" -> meetsDemoIncomeCondition;
            default -> throw new IllegalArgumentException("Unknown demo eligibility condition");
        };
    }
}
