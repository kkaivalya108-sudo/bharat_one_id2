package in.bharatoneid.eligibility.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Evaluates the small, fictional boolean rule set without storing applicants' answers. */
public class EligibilityEvaluator {

    public EligibilityDecision evaluate(UUID rulesetId, int rulesetVersion, List<EligibilityRule> rules,
            DemoEligibilityAnswers answers) {
        List<String> reasonCodes = new ArrayList<>();
        List<String> messages = new ArrayList<>();

        for (EligibilityRule rule : rules) {
            if (answers.answerFor(rule.conditionKey()) != rule.expectedValue()) {
                reasonCodes.add(rule.failureCode());
                messages.add(rule.message());
            }
        }

        EligibilityOutcome outcome = reasonCodes.isEmpty()
                ? EligibilityOutcome.ELIGIBLE
                : EligibilityOutcome.NOT_ELIGIBLE;
        return new EligibilityDecision(rulesetId, rulesetVersion, outcome,
                List.copyOf(reasonCodes), List.copyOf(messages));
    }
}
