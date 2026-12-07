package in.bharatoneid.audit.application;

import java.util.UUID;
import java.util.List;

import in.bharatoneid.common.web.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Writes security history using the application's INSERT-only database permission. */
@Service
public class AuditLogService {

    private final JdbcTemplate jdbc;

    public AuditLogService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void accountCreated(UUID personId) {
        append(personId, "identity.account.created", "person", personId);
    }

    public void signInSucceeded(UUID personId) {
        append(personId, "identity.sign-in.succeeded", "person", personId);
    }

    public void demoApplicationSubmitted(UUID personId, UUID applicationId) {
        append(personId, "demo.application.submitted", "service-application", applicationId);
    }

    public void programCreated(UUID staffPersonId, UUID programId) {
        append(staffPersonId, "program.catalog.created", "program", programId);
    }

    public void demoApplicationWithdrawn(UUID personId, UUID applicationId) {
        append(personId, "demo.application.withdrawn", "service-application", applicationId);
    }

    public void demoApplicationReviewed(UUID staffPersonId, UUID applicationId) {
        append(staffPersonId, "demo.application.reviewed", "service-application", applicationId);
    }

    public void demoApplicationInformationProvided(UUID personId, UUID applicationId) {
        append(personId, "demo.application.information-provided", "service-application", applicationId);
    }

    public void demoEligibilityEvaluated(UUID personId, UUID applicationId) {
        append(personId, "demo.eligibility.evaluated", "service-application", applicationId);
    }

    public void demoProfileUpdated(UUID personId) {
        append(personId, "identity.demo-profile.updated", "person", personId);
    }

    public void personalDataExported(UUID personId) {
        append(personId, "identity.personal-data.exported", "person", personId);
    }

    /** Returns a small, newest-first activity view for the signed-in account only. */
    public List<RecentActivity> recentActivity(UUID personId, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 10));
        return queryActivity(personId, safeLimit, 0);
    }

    public AuditActivityPage activityPage(UUID personId, int requestedPage, int pageSize) {
        int safePageSize = Math.max(1, Math.min(pageSize, 50));
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs WHERE actor_ref = ?",
                Long.class, personId.toString());
        long totalItems = count == null ? 0 : count;
        long totalPages = (totalItems + safePageSize - 1) / safePageSize;
        long lastPage = Math.max(0, totalPages - 1);
        int safePage = (int) Math.min(Math.max(0L, requestedPage), lastPage);
        List<RecentActivity> items = queryActivity(personId, safePageSize, (long) safePage * safePageSize);
        return new AuditActivityPage(items, safePage, (int) totalPages, totalItems, safePageSize);
    }

    private List<RecentActivity> queryActivity(UUID personId, int limit, long offset) {
        return jdbc.query("""
                SELECT occurred_at, action
                FROM audit_logs
                WHERE actor_ref = ?
                ORDER BY occurred_at DESC, id DESC
                LIMIT ? OFFSET ?
                """, (resultSet, rowNumber) -> new RecentActivity(
                resultSet.getTimestamp("occurred_at").toInstant(), describe(resultSet.getString("action"))),
                personId.toString(), limit, offset);
    }

    private String describe(String action) {
        return switch (action) {
            case "identity.account.created" -> "Your local demo account was created";
            case "identity.sign-in.succeeded" -> "You signed in";
            case "demo.application.submitted" -> "You submitted a practice application";
            case "demo.eligibility.evaluated" -> "The fictional demo rules were evaluated";
            case "identity.demo-profile.updated" -> "You updated your OneID demo profile";
            case "demo.application.withdrawn" -> "You withdrew a practice application";
            case "demo.application.reviewed" -> "You reviewed a demo application";
            case "demo.application.information-provided" -> "You confirmed information for a demo application";
            case "identity.personal-data.exported" -> "You downloaded a copy of your demo data";
            default -> "Account activity recorded";
        };
    }

    private void append(UUID personId, String action, String resourceType, UUID resourceId) {
        String correlationValue = MDC.get(CorrelationIdFilter.MDC_KEY);
        UUID correlationId = parseUuid(correlationValue);

        jdbc.update("""
                INSERT INTO audit_logs
                    (actor_ref, action, resource_type, resource_ref, correlation_id, outcome, metadata)
                VALUES (?, ?, ?, ?, ?, ?, CAST(? AS jsonb))
                """,
                personId.toString(),
                action,
                resourceType,
                resourceId.toString(),
                correlationId,
                "success",
                "{}");
    }

    private UUID parseUuid(String value) {
        if (value == null) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
