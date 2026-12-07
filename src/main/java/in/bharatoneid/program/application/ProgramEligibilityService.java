package in.bharatoneid.program.application;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import in.bharatoneid.eligibility.application.EligibilityEvaluationService;
import in.bharatoneid.eligibility.domain.DemoEligibilityAnswers;
import in.bharatoneid.identity.application.OneIdDocumentService;
import in.bharatoneid.identity.application.OneIdProfileService.DemoProfile;
import in.bharatoneid.program.persistence.Program;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProgramEligibilityService {
    private final JdbcTemplate jdbc;
    private final EligibilityEvaluationService booleanRules;
    private final OneIdDocumentService documents;

    public ProgramEligibilityService(JdbcTemplate jdbc, EligibilityEvaluationService booleanRules,
            OneIdDocumentService documents) {
        this.jdbc = jdbc;
        this.booleanRules = booleanRules;
        this.documents = documents;
    }

    @Transactional(readOnly = true)
    public Assessment assess(Program program, DemoProfile profile) {
        Criteria criteria = jdbc.query("SELECT min_age_years, eligible_state_or_territory, max_annual_income, required_caste_category, required_document_category, criteria_summary, source_name, source_url, version FROM program_criteria WHERE program_id = ? AND version = ?",
                rs -> rs.next() ? new Criteria(rs.getObject("min_age_years") == null ? null : ((Number) rs.getObject("min_age_years")).intValue(), rs.getString("eligible_state_or_territory"), rs.getObject("max_annual_income", Long.class),
                        rs.getString("required_caste_category"), rs.getString("required_document_category"),
                        rs.getString("criteria_summary"), rs.getString("source_name"), rs.getString("source_url"), rs.getInt("version")) : null,
                program.getId(), program.getCriteriaVersion());
        if (criteria == null) return new Assessment(false, List.of("Programme criteria are not set up yet."), "", "", "", 0);

        List<String> reasons = new ArrayList<>();
        var ruleDecision = booleanRules.evaluate(program, answersFor(program, profile));
        reasons.addAll(ruleDecision.messages());
        if (criteria.eligibleState() != null && !criteria.eligibleState().equalsIgnoreCase(profile.stateOrTerritory().strip())) {
            reasons.add("This programme's profile pre-screen is for " + criteria.eligibleState() + ".");
        }
        LocalDate today = LocalDate.now();
        if (criteria.minimumAge() != null) {
            if (profile.birthDate() == null) reasons.add("Add a date of birth to check the minimum age requirement.");
            else if (Period.between(profile.birthDate(), today).getYears() < criteria.minimumAge()) reasons.add("The minimum age for this programme is " + criteria.minimumAge() + ".");
        }
        if (criteria.maximumIncome() != null) {
            if (profile.annualHouseholdIncome() == null) reasons.add("Add annual household income to check the income limit.");
            else if (profile.annualHouseholdIncome() > criteria.maximumIncome()) reasons.add("Annual household income is above the programme limit.");
        }
        if (criteria.requiredCaste() != null && !criteria.requiredCaste().equals(profile.casteCategory())) {
            reasons.add(profile.casteCategory().equals("NOT_SET") ? "Add a profile category to check this requirement." : "The saved profile category does not match this programme requirement.");
        }
        if (criteria.requiredDocument() != null && documents.list(profile.personId()).stream().noneMatch(d -> d.category().equals(criteria.requiredDocument()))) {
            reasons.add("Add the required " + criteria.requiredDocument().replace('_', ' ').toLowerCase() + " image to OneID.");
        }
        return new Assessment(reasons.isEmpty(), List.copyOf(reasons), criteria.summary(), criteria.sourceName(), criteria.sourceUrl(), criteria.version());
    }

    /** Supplies harmless defaults for older immutable boolean rulesets; current matches use profile criteria. */
    public DemoEligibilityAnswers answersFor(Program program, DemoProfile profile) {
        // The old demo rules used two practice checkboxes. Those questions have been removed.
        // Current programme matching comes from the saved profile criteria below; old rulesets
        // can still be evaluated for already-submitted applications without asking the user again.
        return new DemoEligibilityAnswers(true, true);
    }

    public record Assessment(boolean eligible, List<String> reasons, String criteriaSummary,
            String sourceName, String sourceUrl, int version) { }
    private record Criteria(Integer minimumAge, String eligibleState, Long maximumIncome, String requiredCaste,
            String requiredDocument, String summary, String sourceName, String sourceUrl, int version) { }
}
