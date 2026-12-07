package in.bharatoneid.eligibility.persistence;

import java.time.Instant;
import java.util.UUID;

import in.bharatoneid.program.persistence.Program;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "eligibility_rulesets")
public class EligibilityRuleset {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false, updatable = false)
    private Program program;

    @Column(nullable = false, updatable = false)
    private int version;

    @Column(nullable = false, length = 300, updatable = false)
    private String description;

    @Column(name = "effective_from", nullable = false, updatable = false)
    private Instant effectiveFrom;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected EligibilityRuleset() {
    }

    public UUID getId() { return id; }
    public Program getProgram() { return program; }
    public int getVersion() { return version; }
    public String getDescription() { return description; }
    public Instant getEffectiveFrom() { return effectiveFrom; }
    public Instant getCreatedAt() { return createdAt; }
}
