package in.bharatoneid.eligibility.domain;

import java.util.List;
import java.util.UUID;

public record EligibilityDecision(UUID rulesetId, int rulesetVersion, EligibilityOutcome outcome,
        List<String> reasonCodes, List<String> messages) {
}
