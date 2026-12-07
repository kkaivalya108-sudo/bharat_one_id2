package in.bharatoneid.security;

import java.util.LinkedHashMap;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

/** Adds the typed OneID as a Keycloak login hint; it never sends the password through this app. */
public class OneIdAuthorizationRequestResolver implements OAuth2AuthorizationRequestResolver {
    private final DefaultOAuth2AuthorizationRequestResolver delegate;

    public OneIdAuthorizationRequestResolver(ClientRegistrationRepository registrations) {
        this.delegate = new DefaultOAuth2AuthorizationRequestResolver(registrations, "/oauth2/authorization");
    }

    @Override
    public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
        return addLoginHint(delegate.resolve(request), request);
    }

    @Override
    public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String clientRegistrationId) {
        return addLoginHint(delegate.resolve(request, clientRegistrationId), request);
    }

    private OAuth2AuthorizationRequest addLoginHint(OAuth2AuthorizationRequest original, HttpServletRequest request) {
        if (original == null) return null;
        String oneId = request.getParameter("oneIdNumber");
        if (oneId == null || !oneId.matches("(?i)BOI-[A-F0-9]{32}")) return original;
        var parameters = new LinkedHashMap<>(original.getAdditionalParameters());
        parameters.put("login_hint", oneId.toUpperCase());
        // A Keycloak SSO cookie from a previous OneID must not silently
        // authenticate a different OneID selected on this app's login page.
        parameters.put("prompt", "login");
        return OAuth2AuthorizationRequest.from(original).additionalParameters(parameters).build();
    }
}
