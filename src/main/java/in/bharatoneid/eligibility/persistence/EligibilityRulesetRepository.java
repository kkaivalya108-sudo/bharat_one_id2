package in.bharatoneid.eligibility.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EligibilityRulesetRepository extends JpaRepository<EligibilityRuleset, UUID> {

    Optional<EligibilityRuleset> findFirstByProgram_IdAndEffectiveFromLessThanEqualOrderByVersionDesc(
            UUID programId, Instant effectiveAt);
}
