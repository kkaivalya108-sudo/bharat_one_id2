package in.bharatoneid.audit.application;

import java.time.Instant;

/** A safe display item for the account's recent activity list. */
public record RecentActivity(Instant occurredAt, String description) {
}
