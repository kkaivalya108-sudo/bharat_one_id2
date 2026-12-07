package in.bharatoneid.identity.application;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import in.bharatoneid.audit.application.AuditLogService;
import in.bharatoneid.identity.persistence.Person;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component
public class IdentityLoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final IdentityAccountService accounts;
    private final AuditLogService auditLog;
    private final KeycloakAccountProvisioner keycloak;

    public IdentityLoginSuccessHandler(IdentityAccountService accounts, AuditLogService auditLog,
            KeycloakAccountProvisioner keycloak) {
        this.accounts = accounts;
        this.auditLog = auditLog;
        this.keycloak = keycloak;
        setDefaultTargetUrl("/");
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {
        OAuth2AuthenticationToken oauth = (OAuth2AuthenticationToken) authentication;
        OidcUser user = (OidcUser) oauth.getPrincipal();
        HttpSession session = request.getSession(false);
        Object expectedOneId = session == null ? null : session.getAttribute("oneid.login.expected");
        if (expectedOneId instanceof String oneId) {
            boolean matches;
            try {
                matches = keycloak.matchesOneIdSubject(oneId, user.getSubject());
            } catch (RuntimeException unavailable) {
                rejectLogin(request, response, "accountCheckUnavailable");
                return;
            }
            if (!matches) {
                rejectLogin(request, response, "accountMismatch");
                return;
            }
            session.removeAttribute("oneid.login.expected");
        }
        Person person = accounts.findOrCreate(user.getIssuer().toString(), user.getSubject());
        auditLog.signInSucceeded(person.getId());
        if (expectedOneId instanceof String) {
            response.sendRedirect("/");
            return;
        }
        super.onAuthenticationSuccess(request, response, authentication);
    }

    private static void rejectLogin(HttpServletRequest request, HttpServletResponse response, String reason)
            throws IOException {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        response.sendRedirect("/login?" + reason);
    }
}
