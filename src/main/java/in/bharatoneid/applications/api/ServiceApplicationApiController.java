package in.bharatoneid.applications.api;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import in.bharatoneid.applications.application.ServiceApplicationService;
import in.bharatoneid.applications.application.DemoApplicationStatus;
import in.bharatoneid.eligibility.domain.EligibilityOutcome;
import in.bharatoneid.identity.application.IdentityAccountService;
import in.bharatoneid.identity.application.OneIdProfileService;
import in.bharatoneid.identity.persistence.Person;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/service-applications")
public class ServiceApplicationApiController {

    private final ServiceApplicationService applications;
    private final IdentityAccountService accounts;
    private final OneIdProfileService profiles;

    public ServiceApplicationApiController(ServiceApplicationService applications, IdentityAccountService accounts,
            OneIdProfileService profiles) {
        this.applications = applications;
        this.accounts = accounts;
        this.profiles = profiles;
    }

    @GetMapping
    public ApplicationPageResponse listMine(@AuthenticationPrincipal Jwt token,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "ALL") DemoApplicationStatus status,
            @RequestParam(required = false) UUID programId) {
        if (page < 0 || size < 1 || size > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Page must be 0 or greater and size must be between 1 and 50");
        }
        Person person = currentPerson(token);
        var applicationPage = applications.listPageForPerson(person.getId(), page, size, status, programId);
        return ApplicationPageResponse.from(applicationPage);
    }

    @PostMapping
    public ResponseEntity<ApplicationDetailsResponse> submit(@AuthenticationPrincipal Jwt token,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @Valid @RequestBody CreateApplicationRequest request) {
        Person person = currentPerson(token);
        var application = applications.submitDemoApplication(person.getId(), request.programId(),
                profiles.eligibilityAnswers(person.getId()),
                idempotencyKey);
        var details = applications.detailsForPerson(application.getId(), person.getId());
        return ResponseEntity.created(URI.create("/api/v1/service-applications/" + application.getId()))
                .body(ApplicationDetailsResponse.from(details));
    }

    @GetMapping("/{applicationId}")
    public ApplicationDetailsResponse getMine(@AuthenticationPrincipal Jwt token,
            @PathVariable UUID applicationId) {
        Person person = currentPerson(token);
        return ApplicationDetailsResponse.from(applications.detailsForPerson(applicationId, person.getId()));
    }

    @PostMapping("/{applicationId}/withdraw")
    public ResponseEntity<Void> withdraw(@AuthenticationPrincipal Jwt token,
            @PathVariable UUID applicationId) {
        Person person = currentPerson(token);
        applications.withdrawDemoApplication(applicationId, person.getId());
        return ResponseEntity.noContent().build();
    }

    private Person currentPerson(Jwt token) {
        if (token.getSubject() == null || token.getIssuer() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Access token is missing required identity claims");
        }
        return accounts.findOrCreate(token.getIssuer().toString(), token.getSubject());
    }

    public record CreateApplicationRequest(
            @NotNull UUID programId,
            @NotNull Boolean demoAcknowledged) {

        @AssertTrue(message = "demoAcknowledged must be true")
        public boolean isDemoAcknowledged() {
            return Boolean.TRUE.equals(demoAcknowledged);
        }
    }

    public record ApplicationResponse(UUID id, String programName, String status, Instant submittedAt,
            EligibilityOutcome eligibilityOutcome, int rulesetVersion, int programCriteriaVersion) {
        static ApplicationResponse from(ServiceApplicationService.ApplicationSummary summary) {
            return new ApplicationResponse(summary.id(), summary.programName(), summary.status(),
                    summary.submittedAt(), summary.eligibilityOutcome(), summary.rulesetVersion(),
                    summary.programCriteriaVersion());
        }
    }

    public record ApplicationPageResponse(List<ApplicationResponse> items, int page, int size, long totalItems,
            int totalPages, boolean hasNext, boolean hasPrevious) {
        static ApplicationPageResponse from(ServiceApplicationService.ApplicationPage page) {
            return new ApplicationPageResponse(page.items().stream().map(ApplicationResponse::from).toList(),
                    page.page(), page.size(), page.totalItems(), page.totalPages(), page.hasNext(),
                    page.hasPrevious());
        }
    }

    public record ApplicationDetailsResponse(UUID id, String programName, String status, Instant submittedAt,
            EligibilityOutcome eligibilityOutcome, int rulesetVersion, int programCriteriaVersion,
            List<EventResponse> history,
            boolean canWithdraw) {
        static ApplicationDetailsResponse from(ServiceApplicationService.ApplicationDetails details) {
            return new ApplicationDetailsResponse(details.id(), details.programName(), details.status(),
                    details.submittedAt(), details.eligibilityOutcome(), details.rulesetVersion(),
                    details.programCriteriaVersion(),
                    details.history().stream().map(event -> new EventResponse(event.description(), event.occurredAt()))
                            .toList(),
                    details.canWithdraw());
        }
    }

    public record EventResponse(String description, Instant occurredAt) {
    }
}
