package in.bharatoneid.eligibility.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EligibilityConditionRepository extends JpaRepository<EligibilityCondition, UUID> {

    List<EligibilityCondition> findAllByRuleset_IdOrderBySortOrderAsc(UUID rulesetId);
}
