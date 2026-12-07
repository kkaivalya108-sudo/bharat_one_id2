package in.bharatoneid.applications.application;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import in.bharatoneid.audit.application.AuditLogService;
import in.bharatoneid.eligibility.domain.EligibilityOutcome;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

/** Metadata-only staff workflow for fictional demo applications. */
@Service
public class ApplicationAdministrationService {

    private static final String APPLICATION_LIFECYCLE_LOCK = "demo-application-lifecycle";

    private final JdbcTemplate jdbc;
    private final AuditLogService auditLog;

    public ApplicationAdministrationService(JdbcTemplate jdbc, AuditLogService auditLog) {
        this.jdbc = jdbc;
        this.auditLog = auditLog;
    }

    @Transactional(readOnly = true)
    public AdminDashboard dashboard() {
        Long people = jdbc.queryForObject("SELECT COUNT(*) FROM persons", Long.class);
        Long applications = jdbc.queryForObject("SELECT COUNT(*) FROM service_applications", Long.class);
        List<StatusCount> statuses = jdbc.query(statusQuery() + " SELECT status, COUNT(*) AS total FROM current_status GROUP BY status ORDER BY status",
                (rs, row) -> new StatusCount(rs.getString("status"), rs.getLong("total")));
        List<ProgramCount> programs = jdbc.query("""
                SELECT program.name, COUNT(application.id) AS total
                FROM programs program
                LEFT JOIN service_applications application ON application.program_id = program.id
                GROUP BY program.id, program.name
                ORDER BY program.name
                """, (rs, row) -> new ProgramCount(rs.getString("name"), rs.getLong("total")));
        return new AdminDashboard(people == null ? 0 : people, applications == null ? 0 : applications,
                statuses, programs);
    }

    @Transactional(readOnly = true)
    public List<AdminApplicationRow> listApplications(String statusFilter) {
        String normalized = normalizeStatusFilter(statusFilter);
        return jdbc.query(statusQuery() + """
                SELECT application.id, program.name AS program_name, current_status.status,
                       application.submitted_at, application.eligibility_outcome,
                       ruleset.version AS ruleset_version
                FROM service_applications application
                JOIN programs program ON program.id = application.program_id
                JOIN eligibility_rulesets ruleset ON ruleset.id = application.eligibility_ruleset_id
                JOIN current_status ON current_status.application_id = application.id
                WHERE (? = 'ALL' OR current_status.status = ?)
                ORDER BY application.submitted_at DESC
                LIMIT 200
                """, (rs, row) -> new AdminApplicationRow(rs.getObject("id", UUID.class),
                        rs.getString("program_name"), rs.getString("status"),
                        rs.getTimestamp("submitted_at").toInstant(),
                        EligibilityOutcome.valueOf(rs.getString("eligibility_outcome")),
                        rs.getInt("ruleset_version")), normalized, normalized);
    }

    @Transactional(readOnly = true)
    public AdminApplicationDetails details(UUID applicationId) {
        List<AdminApplicationRow> rows = jdbc.query(statusQuery() + """
                SELECT application.id, program.name AS program_name, current_status.status,
                       application.submitted_at, application.eligibility_outcome,
                       ruleset.version AS ruleset_version
                FROM service_applications application
                JOIN programs program ON program.id = application.program_id
                JOIN eligibility_rulesets ruleset ON ruleset.id = application.eligibility_ruleset_id
                JOIN current_status ON current_status.application_id = application.id
                WHERE application.id = ?
                """, (rs, row) -> new AdminApplicationRow(rs.getObject("id", UUID.class),
                        rs.getString("program_name"), rs.getString("status"),
                        rs.getTimestamp("submitted_at").toInstant(),
                        EligibilityOutcome.valueOf(rs.getString("eligibility_outcome")),
                        rs.getInt("ruleset_version")), applicationId);
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Demo application was not found");
        }
        List<ReviewHistoryItem> history = jdbc.query("""
                SELECT event.description, event.occurred_at FROM (
                    SELECT 'Application submitted' AS description, submitted_at AS occurred_at
                    FROM service_applications WHERE id = ?
                    UNION ALL
                    SELECT CASE status_event.to_status
                               WHEN 'SUBMITTED' THEN 'Applicant confirmed requested information (demo)'
                               WHEN 'NEEDS_INFORMATION' THEN 'More information requested (demo)'
                               WHEN 'APPROVED' THEN 'Marked approved (demo)'
                               WHEN 'DECLINED' THEN 'Marked declined (demo)'
                           END AS description, status_event.occurred_at
                    FROM application_status_events status_event WHERE status_event.application_id = ?
                    UNION ALL
                    SELECT 'Withdrawn by applicant (demo)' AS description, event.occurred_at
                    FROM application_events event
                    WHERE event.application_id = ? AND event.event_type = 'demo.application.withdrawn'
                ) event
                ORDER BY event.occurred_at
                """, (rs, row) -> new ReviewHistoryItem(rs.getString("description"),
                        rs.getTimestamp("occurred_at").toInstant()), applicationId, applicationId, applicationId);
        String status = rows.get(0).status();
        return new AdminApplicationDetails(rows.get(0), history,
                status.equals("SUBMITTED") || status.equals("NEEDS_INFORMATION"));
    }

    @Transactional
    public void review(UUID applicationId, UUID actorPersonId, ReviewDecision decision) {
        jdbc.query("SELECT pg_advisory_xact_lock(hashtext(?), hashtext(?))",
                (RowCallbackHandler) rs -> rs.getObject(1), APPLICATION_LIFECYCLE_LOCK, applicationId.toString());
        Integer exists = jdbc.query("SELECT id FROM service_applications WHERE id = ? FOR UPDATE",
                (rs, row) -> 1, applicationId).stream().findFirst().orElse(null);
        if (exists == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Demo application was not found");
        }
        String current = currentStatus(applicationId);
        if (!current.equals("SUBMITTED") && !current.equals("NEEDS_INFORMATION")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This demo application is already closed");
        }
        if (current.equals(decision.targetStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Choose a different review decision");
        }
        jdbc.update("""
                INSERT INTO application_status_events
                    (id, application_id, actor_person_id, from_status, to_status, reason_code, occurred_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, UUID.randomUUID(), applicationId, actorPersonId, current, decision.targetStatus(),
                decision.reasonCode(), OffsetDateTime.now(ZoneOffset.UTC));
        auditLog.demoApplicationReviewed(actorPersonId, applicationId);
    }

    private String currentStatus(UUID applicationId) {
        return jdbc.query(statusQuery() + "SELECT status FROM current_status WHERE application_id = ?",
                (rs, row) -> rs.getString("status"), applicationId).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demo application was not found"));
    }

    private String normalizeStatusFilter(String statusFilter) {
        if (statusFilter == null || statusFilter.isBlank() || statusFilter.equals("ALL")) {
            return "ALL";
        }
        if (List.of("SUBMITTED", "NEEDS_INFORMATION", "APPROVED", "DECLINED", "WITHDRAWN").contains(statusFilter)) {
            return statusFilter;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status filter is not supported");
    }

    private String statusQuery() {
        return """
                WITH latest_review AS (
                    SELECT DISTINCT ON (application_id) application_id, to_status
                    FROM application_status_events
                    ORDER BY application_id, occurred_at DESC, id DESC
                ), withdrawn AS (
                    SELECT DISTINCT application_id
                    FROM application_events
                    WHERE event_type = 'demo.application.withdrawn'
                ), current_status AS (
                    SELECT application.id AS application_id,
                           CASE WHEN withdrawn.application_id IS NOT NULL THEN 'WITHDRAWN'
                                ELSE COALESCE(latest_review.to_status, application.status)
                           END AS status
                    FROM service_applications application
                    LEFT JOIN latest_review ON latest_review.application_id = application.id
                    LEFT JOIN withdrawn ON withdrawn.application_id = application.id
                )
                """;
    }

    public enum ReviewDecision {
        REQUEST_INFORMATION("NEEDS_INFORMATION", "DEMO_INFORMATION_REQUESTED"),
        APPROVE("APPROVED", "DEMO_REVIEW_APPROVED"),
        DECLINE("DECLINED", "DEMO_REVIEW_DECLINED");

        private final String targetStatus;
        private final String reasonCode;

        ReviewDecision(String targetStatus, String reasonCode) {
            this.targetStatus = targetStatus;
            this.reasonCode = reasonCode;
        }

        public String targetStatus() { return targetStatus; }
        public String reasonCode() { return reasonCode; }
    }

    public record AdminDashboard(long accountCount, long applicationCount, List<StatusCount> statusCounts,
            List<ProgramCount> programCounts) { }
    public record StatusCount(String status, long count) { }
    public record ProgramCount(String programName, long count) { }
    public record AdminApplicationRow(UUID id, String programName, String status, Instant submittedAt,
            EligibilityOutcome eligibilityOutcome, int rulesetVersion) { }
    public record ReviewHistoryItem(String description, Instant occurredAt) { }
    public record AdminApplicationDetails(AdminApplicationRow application, List<ReviewHistoryItem> history,
            boolean canReview) { }
}
