package in.bharatoneid.applications.persistence;

import java.time.Instant;
import java.util.UUID;

import in.bharatoneid.identity.persistence.Person;
import in.bharatoneid.eligibility.domain.EligibilityOutcome;
import in.bharatoneid.eligibility.persistence.EligibilityRuleset;
import in.bharatoneid.program.persistence.Program;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "service_applications")
public class ServiceApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "person_id", nullable = false, updatable = false)
    private Person person;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false, updatable = false)
    private Program program;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "eligibility_ruleset_id", nullable = false, updatable = false)
    private EligibilityRuleset eligibilityRuleset;

    @Enumerated(EnumType.STRING)
    @Column(name = "eligibility_outcome", nullable = false, length = 24, updatable = false)
    private EligibilityOutcome eligibilityOutcome;

    @Column(name = "program_criteria_version", nullable = false, updatable = false)
    private int programCriteriaVersion;

    @Column(name = "idempotency_key", nullable = false, updatable = false)
    private UUID idempotencyKey;

    @Column(nullable = false, length = 24, updatable = false)
    private String status;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected ServiceApplication() {
    }

    public ServiceApplication(Person person, Program program, EligibilityRuleset eligibilityRuleset,
            EligibilityOutcome eligibilityOutcome, UUID idempotencyKey, String status, Instant submittedAt) {
        this.person = person;
        this.program = program;
        this.eligibilityRuleset = eligibilityRuleset;
        this.eligibilityOutcome = eligibilityOutcome;
        this.programCriteriaVersion = program.getCriteriaVersion();
        this.idempotencyKey = idempotencyKey;
        this.status = status;
        this.submittedAt = submittedAt;
    }

    public UUID getId() { return id; }
    public Person getPerson() { return person; }
    public Program getProgram() { return program; }
    public EligibilityRuleset getEligibilityRuleset() { return eligibilityRuleset; }
    public EligibilityOutcome getEligibilityOutcome() { return eligibilityOutcome; }
    public int getProgramCriteriaVersion() { return programCriteriaVersion; }
    public UUID getIdempotencyKey() { return idempotencyKey; }
    public String getStatus() { return status; }
    public Instant getSubmittedAt() { return submittedAt; }
}
