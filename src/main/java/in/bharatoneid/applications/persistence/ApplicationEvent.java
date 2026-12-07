package in.bharatoneid.applications.persistence;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "application_events")
public class ApplicationEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false, updatable = false)
    private ServiceApplication application;

    @Column(name = "event_type", nullable = false, length = 80, updatable = false)
    private String eventType;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected ApplicationEvent() {
    }

    public ApplicationEvent(ServiceApplication application, String eventType, Instant occurredAt) {
        this.application = application;
        this.eventType = eventType;
        this.occurredAt = occurredAt;
    }

    public UUID getId() { return id; }
    public ServiceApplication getApplication() { return application; }
    public String getEventType() { return eventType; }
    public Instant getOccurredAt() { return occurredAt; }
}
