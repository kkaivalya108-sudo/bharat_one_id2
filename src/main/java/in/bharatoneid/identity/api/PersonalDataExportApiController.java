package in.bharatoneid.identity.api;

import in.bharatoneid.audit.application.AuditLogService;
import in.bharatoneid.identity.application.IdentityAccountService;
import in.bharatoneid.identity.application.PersonalDataExportService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

/** Lets an authenticated API caller download only their own minimized demo data. */
@RestController
@RequestMapping("/api/v1/me/export")
public class PersonalDataExportApiController {

    private final IdentityAccountService accounts;
    private final PersonalDataExportService exports;
    private final AuditLogService auditLogs;

    public PersonalDataExportApiController(IdentityAccountService accounts, PersonalDataExportService exports,
            AuditLogService auditLogs) {
        this.accounts = accounts;
        this.exports = exports;
        this.auditLogs = auditLogs;
    }

    @GetMapping
    public ResponseEntity<?> download(@AuthenticationPrincipal Jwt token) {
        if (token.getSubject() == null || token.getIssuer() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Access token is missing required identity claims");
        }
        var person = accounts.findOrCreate(token.getIssuer().toString(), token.getSubject());
        auditLogs.personalDataExported(person.getId());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bharat-oneid-my-data.json\"")
                .body(exports.exportFor(person));
    }
}
