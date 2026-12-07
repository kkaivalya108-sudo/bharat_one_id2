package in.bharatoneid.eligibility.persistence;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "eligibility_conditions")
public class EligibilityCondition {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ruleset_id", nullable = false, updatable = false)
    private EligibilityRuleset ruleset;

    @Column(name = "condition_key", nullable = false, length = 80, updatable = false)
    private String conditionKey;

    @Column(name = "expected_value", nullable = false, updatable = false)
    private boolean expectedValue;

    @Column(name = "failure_code", nullable = false, length = 80, updatable = false)
    private String failureCode;

    @Column(name = "display_message", nullable = false, length = 300, updatable = false)
    private String displayMessage;

    @Column(name = "sort_order", nullable = false, updatable = false)
    private int sortOrder;

    protected EligibilityCondition() {
    }

    public UUID getId() { return id; }
    public EligibilityRuleset getRuleset() { return ruleset; }
    public String getConditionKey() { return conditionKey; }
    public boolean isExpectedValue() { return expectedValue; }
    public String getFailureCode() { return failureCode; }
    public String getDisplayMessage() { return displayMessage; }
    public int getSortOrder() { return sortOrder; }
}
