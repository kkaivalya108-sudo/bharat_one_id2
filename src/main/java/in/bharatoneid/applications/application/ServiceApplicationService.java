package in.bharatoneid.applications.application;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.HashMap;
import java.util.stream.Collectors;

import in.bharatoneid.applications.persistence.ApplicationEvent;
import in.bharatoneid.applications.persistence.ApplicationEventRepository;
import in.bharatoneid.applications.persistence.ServiceApplication;
import in.bharatoneid.applications.persistence.ServiceApplicationRepository;
import in.bharatoneid.audit.application.AuditLogService;
import in.bharatoneid.eligibility.application.EligibilityEvaluationService;
import in.bharatoneid.eligibility.domain.DemoEligibilityAnswers;
import in.bharatoneid.eligibility.domain.EligibilityDecision;
import in.bharatoneid.identity.persistence.Person;
import in.bharatoneid.identity.persistence.PersonRepository;
import in.bharatoneid.identity.application.OneIdProfileService;
import in.bharatoneid.program.application.ProgramEligibilityService;
import in.bharatoneid.eligibility.persistence.EligibilityRulesetRepository;
import in.bharatoneid.program.application.ProgramCatalogService;
import in.bharatoneid.program.persistence.Program;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;

@Service
public class ServiceApplicationService {

    private final ServiceApplicationRepository applications;
    private final ApplicationEventRepository events;
    private final ProgramCatalogService programs;
    private final AuditLogService auditLog;
    private final PersonRepository people;
    private final EligibilityEvaluationService eligibility;
    private final EligibilityRulesetRepository rulesets;
    private final JdbcTemplate jdbc;
    private final OneIdProfileService profiles;
    private final ProgramEligibilityService programEligibility;

    private static final String WITHDRAWN_EVENT = "demo.application.withdrawn";
    private static final String APPLICATION_LIFECYCLE_LOCK = "demo-application-lifecycle";

    public ServiceApplicationService(ServiceApplicationRepository applications,
            ApplicationEventRepository events, ProgramCatalogService programs, AuditLogService auditLog,
            PersonRepository people, EligibilityEvaluationService eligibility,
            EligibilityRulesetRepository rulesets, JdbcTemplate jdbc,
            OneIdProfileService profiles, ProgramEligibilityService programEligibility) {
        this.applications = applications;
        this.events = events;
        this.programs = programs;
        this.auditLog = auditLog;
        this.people = people;
        this.eligibility = eligibility;
        this.rulesets = rulesets;
        this.jdbc = jdbc;
        this.profiles = profiles;
        this.programEligibility = programEligibility;
    }

    @Transactional
    public ServiceApplication submitDemoApplication(UUID personId, UUID programId, DemoEligibilityAnswers answers,
            UUID idempotencyKey) {
        acquireIdempotencyLock(personId, idempotencyKey);
        var existing = applications.findByPerson_IdAndIdempotencyKey(personId, idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        Person person = people.getReferenceById(personId);
        Program program = programs.findActiveProgram(programId);
        var profile = profiles.find(personId);
        var assessment = programEligibility.assess(program, profile);
        if (!assessment.eligible()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Complete the OneID requirements before applying: " + String.join("; ", assessment.reasons()));
        }
        EligibilityDecision decision = eligibility.evaluate(program, programEligibility.answersFor(program, profile));
        var ruleset = rulesets.getReferenceById(decision.rulesetId());
        Instant now = Instant.now();
        ServiceApplication application = applications.save(new ServiceApplication(person, program, ruleset,
                decision.outcome(), idempotencyKey, "SUBMITTED", now));
        events.save(new ApplicationEvent(application, "demo.application.submitted", now));
        auditLog.demoEligibilityEvaluated(person.getId(), application.getId());
        auditLog.demoApplicationSubmitted(person.getId(), application.getId());
        return application;
    }

    private void acquireIdempotencyLock(UUID personId, UUID idempotencyKey) {
        jdbc.query("SELECT pg_advisory_xact_lock(hashtext(?), hashtext(?))",
                (RowCallbackHandler) resultSet -> resultSet.getObject(1),
                personId.toString(), idempotencyKey.toString());
    }

    @Transactional
    public void withdrawDemoApplication(UUID applicationId, UUID personId) {
        jdbc.query("SELECT pg_advisory_xact_lock(hashtext(?), hashtext(?))",
                (RowCallbackHandler) resultSet -> resultSet.getObject(1),
                APPLICATION_LIFECYCLE_LOCK, applicationId.toString());

        ServiceApplication application = applications.findByIdAndPerson_Id(applicationId, personId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application was not found"));
        String status = currentStatus(applicationId);
        if (status.equals("WITHDRAWN")) {
            return;
        }
        if (!status.equals("SUBMITTED") && !status.equals("NEEDS_INFORMATION")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This demo application is closed and can no longer be withdrawn");
        }

        Instant now = Instant.now();
        events.save(new ApplicationEvent(application, WITHDRAWN_EVENT, now));
        auditLog.demoApplicationWithdrawn(personId, applicationId);
    }

    @Transactional
    public void confirmDemoInformationProvided(UUID applicationId, UUID personId) {
        jdbc.query("SELECT pg_advisory_xact_lock(hashtext(?), hashtext(?))",
                (RowCallbackHandler) resultSet -> resultSet.getObject(1),
                APPLICATION_LIFECYCLE_LOCK, applicationId.toString());
        ServiceApplication application = applications.findByIdAndPerson_Id(applicationId, personId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application was not found"));
        String status = currentStatus(applicationId);
        if (!status.equals("NEEDS_INFORMATION")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This demo application is not waiting for information");
        }
        jdbc.update("""
                INSERT INTO application_status_events
                    (id, application_id, actor_person_id, from_status, to_status, reason_code, occurred_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, UUID.randomUUID(), applicationId, personId, status, "SUBMITTED",
                "DEMO_APPLICANT_CONFIRMED_INFORMATION", OffsetDateTime.now(ZoneOffset.UTC));
        auditLog.demoApplicationInformationProvided(personId, applicationId);
    }

    @Transactional(readOnly = true)
    public List<ApplicationSummary> listForPerson(UUID personId) {
        List<ServiceApplication> personApplications = applications.findAllByPerson_IdOrderBySubmittedAtDesc(personId);
        Map<UUID, String> statuses = currentStatuses(personApplications);
        return personApplications.stream()
                .map(application -> new ApplicationSummary(application.getId(),
                        application.getProgram().getName(), statuses.getOrDefault(application.getId(), application.getStatus()), application.getSubmittedAt(),
                        application.getEligibilityOutcome(), application.getEligibilityRuleset().getVersion(),
                        application.getProgramCriteriaVersion()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ApplicationPage listPageForPerson(UUID personId, int pageNumber, int pageSize,
            DemoApplicationStatus status, UUID programId) {
        String statusFilter = status == null || status == DemoApplicationStatus.ALL ? null : status.name();
        Page<ServiceApplication> applicationPage = applications.findPageByPersonStatusAndProgram(personId,
                statusFilter, programId, PageRequest.of(pageNumber, pageSize));
        List<ServiceApplication> pageItems = applicationPage.getContent();
        Map<UUID, String> statuses = currentStatuses(pageItems);
        List<ApplicationSummary> items = pageItems.stream()
                .map(application -> new ApplicationSummary(application.getId(),
                        application.getProgram().getName(), statuses.getOrDefault(application.getId(), application.getStatus()),
                        application.getSubmittedAt(), application.getEligibilityOutcome(),
                        application.getEligibilityRuleset().getVersion(), application.getProgramCriteriaVersion()))
                .toList();
        return new ApplicationPage(items, applicationPage.getNumber(), applicationPage.getSize(),
                applicationPage.getTotalElements(), applicationPage.getTotalPages(), applicationPage.hasNext(),
                applicationPage.hasPrevious());
    }

    @Transactional(readOnly = true)
    public ApplicationDetails detailsForPerson(UUID applicationId, UUID personId) {
        ServiceApplication application = applications.findByIdAndPerson_Id(applicationId, personId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application was not found"));
        List<ApplicationEventSummary> history = jdbc.query("""
                SELECT description, occurred_at FROM (
                    SELECT 'Demo application submitted' AS description, submitted_at AS occurred_at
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
                    SELECT 'Demo application withdrawn' AS description, event.occurred_at
                    FROM application_events event
                    WHERE event.application_id = ? AND event.event_type = 'demo.application.withdrawn'
                ) history ORDER BY occurred_at
                """, (rs, row) -> new ApplicationEventSummary(rs.getString("description"),
                        rs.getTimestamp("occurred_at").toInstant()), applicationId, applicationId, applicationId);
        String status = currentStatus(applicationId);
        return new ApplicationDetails(application.getId(), application.getProgram().getName(),
                status, application.getSubmittedAt(),
                application.getEligibilityOutcome(), application.getEligibilityRuleset().getVersion(),
                application.getProgramCriteriaVersion(), history,
                status.equals("SUBMITTED") || status.equals("NEEDS_INFORMATION"));
    }

    private Map<UUID, String> currentStatuses(List<ServiceApplication> applications) {
        if (applications.isEmpty()) return Map.of();
        List<UUID> ids = applications.stream().map(ServiceApplication::getId).toList();
        String placeholders = ids.stream().map(id -> "?").collect(Collectors.joining(","));
        Map<UUID, String> statuses = new HashMap<>();
        jdbc.query("""
                WITH latest_review AS (
                    SELECT DISTINCT ON (application_id) application_id, to_status
                    FROM application_status_events ORDER BY application_id, occurred_at DESC, id DESC
                ), withdrawn AS (
                    SELECT DISTINCT application_id FROM application_events
                    WHERE event_type = 'demo.application.withdrawn'
                )
                SELECT application.id, CASE WHEN withdrawn.application_id IS NOT NULL THEN 'WITHDRAWN'
                     ELSE COALESCE(latest_review.to_status, application.status) END AS status
                FROM service_applications application
                LEFT JOIN latest_review ON latest_review.application_id = application.id
                LEFT JOIN withdrawn ON withdrawn.application_id = application.id
                WHERE application.id IN (""" + placeholders + ")",
                (RowCallbackHandler) rs -> statuses.put(rs.getObject("id", UUID.class), rs.getString("status")),
                ids.toArray());
        return statuses;
    }

    private String currentStatus(UUID applicationId) {
        return jdbc.query("""
                WITH latest_review AS (
                    SELECT to_status FROM application_status_events
                    WHERE application_id = ? ORDER BY occurred_at DESC, id DESC LIMIT 1
                )
                SELECT CASE WHEN EXISTS (SELECT 1 FROM application_events
                                        WHERE application_id = ? AND event_type = 'demo.application.withdrawn')
                            THEN 'WITHDRAWN'
                            ELSE COALESCE((SELECT to_status FROM latest_review),
                                          (SELECT status FROM service_applications WHERE id = ?))
                       END
                """, (rs, row) -> rs.getString(1), applicationId, applicationId, applicationId)
                .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Application was not found"));
    }

    public record ApplicationSummary(UUID id, String programName, String status, Instant submittedAt,
            in.bharatoneid.eligibility.domain.EligibilityOutcome eligibilityOutcome, int rulesetVersion,
            int programCriteriaVersion) {
    }

    public record ApplicationPage(List<ApplicationSummary> items, int page, int size, long totalItems,
            int totalPages, boolean hasNext, boolean hasPrevious) {
    }

    public record ApplicationEventSummary(String description, Instant occurredAt) {
    }

    public record ApplicationDetails(UUID id, String programName, String status, Instant submittedAt,
            in.bharatoneid.eligibility.domain.EligibilityOutcome eligibilityOutcome, int rulesetVersion,
            int programCriteriaVersion, List<ApplicationEventSummary> history, boolean canWithdraw) {
    }
}
