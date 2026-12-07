package in.bharatoneid.audit.api;

import in.bharatoneid.audit.application.AuditActivityPage;
import in.bharatoneid.audit.application.AuditLogService;
import in.bharatoneid.identity.application.IdentityAccountService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Read-only API for the authenticated person's own safe activity history. */
@RestController
@RequestMapping("/api/v1/me/activity")
public class AccountActivityApiController {

    private final AuditLogService auditLogs;
    private final IdentityAccountService accounts;

    public AccountActivityApiController(AuditLogService auditLogs, IdentityAccountService accounts) {
        this.auditLogs = auditLogs;
        this.accounts = accounts;
    }

    @GetMapping
    public ActivityPageResponse activity(@AuthenticationPrincipal Jwt token,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Page must be 0 or greater and size must be between 1 and 50");
        }
        if (token.getSubject() == null || token.getIssuer() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Access token is missing required identity claims");
        }
        var person = accounts.findOrCreate(token.getIssuer().toString(), token.getSubject());
        return ActivityPageResponse.from(auditLogs.activityPage(person.getId(), page, size));
    }

    public record ActivityEventResponse(String description, Instant occurredAt) {
    }

    public record ActivityPageResponse(List<ActivityEventResponse> items, int page, int size,
            long totalItems, int totalPages, boolean hasNext, boolean hasPrevious) {
        static ActivityPageResponse from(AuditActivityPage page) {
            return new ActivityPageResponse(page.items().stream()
                    .map(item -> new ActivityEventResponse(item.description(), item.occurredAt())).toList(),
                    page.page(), page.pageSize(), page.totalItems(), page.totalPages(), page.hasNext(),
                    page.hasPrevious());
        }
    }
}
