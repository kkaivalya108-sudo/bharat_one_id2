package in.bharatoneid.eligibility.application;

import java.time.Instant;

import in.bharatoneid.eligibility.domain.DemoEligibilityAnswers;
import in.bharatoneid.eligibility.domain.EligibilityDecision;
import in.bharatoneid.eligibility.domain.EligibilityEvaluator;
import in.bharatoneid.eligibility.domain.EligibilityRule;
import in.bharatoneid.eligibility.persistence.EligibilityConditionRepository;
import in.bharatoneid.eligibility.persistence.EligibilityRuleset;
import in.bharatoneid.eligibility.persistence.EligibilityRulesetRepository;
import in.bharatoneid.program.persistence.Program;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EligibilityEvaluationService {

    private final EligibilityRulesetRepository rulesets;
    private final EligibilityConditionRepository conditions;
    private final EligibilityEvaluator evaluator = new EligibilityEvaluator();

    public EligibilityEvaluationService(EligibilityRulesetRepository rulesets,
            EligibilityConditionRepository conditions) {
        this.rulesets = rulesets;
        this.conditions = conditions;
    }

    @Transactional(readOnly = true)
    public EligibilityDecision evaluate(Program program, DemoEligibilityAnswers answers) {
        EligibilityRuleset ruleset = rulesets
                .findFirstByProgram_IdAndEffectiveFromLessThanEqualOrderByVersionDesc(program.getId(), Instant.now())
                .orElseThrow(() -> new IllegalStateException("No effective eligibility ruleset is configured"));

        var rules = conditions.findAllByRuleset_IdOrderBySortOrderAsc(ruleset.getId()).stream()
                .map(condition -> new EligibilityRule(condition.getConditionKey(), condition.isExpectedValue(),
                        condition.getFailureCode(), condition.getDisplayMessage()))
                .toList();

        return evaluator.evaluate(ruleset.getId(), ruleset.getVersion(), rules, answers);
    }
}
