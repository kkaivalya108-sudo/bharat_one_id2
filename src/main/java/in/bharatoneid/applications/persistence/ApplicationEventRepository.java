package in.bharatoneid.applications.persistence;

import java.util.List;
import java.util.Collection;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationEventRepository extends JpaRepository<ApplicationEvent, UUID> {

    List<ApplicationEvent> findAllByApplication_IdOrderByOccurredAtAsc(UUID applicationId);

    List<ApplicationEvent> findAllByApplication_IdInAndEventType(Collection<UUID> applicationIds, String eventType);

    boolean existsByApplication_IdAndEventType(UUID applicationId, String eventType);
}
