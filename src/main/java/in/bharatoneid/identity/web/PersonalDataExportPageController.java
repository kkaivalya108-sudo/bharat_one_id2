package in.bharatoneid.identity.web;

import in.bharatoneid.identity.application.IdentityAccountService;
import in.bharatoneid.identity.application.PersonalDataExportService;
import in.bharatoneid.audit.application.AuditLogService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PersonalDataExportPageController {

    private final IdentityAccountService accounts;
    private final PersonalDataExportService exports;
    private final AuditLogService auditLogs;

    public PersonalDataExportPageController(IdentityAccountService accounts, PersonalDataExportService exports,
            AuditLogService auditLogs) {
        this.accounts = accounts;
        this.exports = exports;
        this.auditLogs = auditLogs;
    }

    @GetMapping("/account/export")
    public ResponseEntity<?> download(@AuthenticationPrincipal OidcUser user) {
        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        auditLogs.personalDataExported(person.getId());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bharat-oneid-my-data.json\"")
                .body(exports.exportFor(person));
    }
}
