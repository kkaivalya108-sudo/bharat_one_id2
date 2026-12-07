package in.bharatoneid.identity.application;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Local-development adapter that creates a Keycloak login for a new OneID. */
@Component
public class KeycloakAccountProvisioner {
    private final RestClient http;
    private final String baseUrl;
    private final String adminUsername;
    private final String adminPassword;

    public KeycloakAccountProvisioner(RestClient.Builder builder,
            @Value("${oneid.keycloak.admin-base-url}") String baseUrl,
            @Value("${oneid.keycloak.admin-username}") String adminUsername,
            @Value("${oneid.keycloak.admin-password}") String adminPassword) {
        this.http = builder.build();
        this.baseUrl = baseUrl.replaceAll("/$", "");
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    public String createAccount(String oneIdNumber, String displayName, String password) {
        String token = adminToken();
        Map<String, Object> newUser = Map.of(
                "username", oneIdNumber,
                "enabled", true,
                "emailVerified", true,
                "email", oneIdNumber.toLowerCase(java.util.Locale.ROOT) + "@example.test",
                "firstName", displayName,
                "lastName", "OneID Demo",
                "attributes", Map.of("bharatOneId", List.of(oneIdNumber)));
        URI location = http.post()
                .uri(baseUrl + "/admin/realms/bharat-oneid/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(newUser)
                .retrieve()
                .toBodilessEntity()
                .getHeaders().getLocation();
        if (location == null || location.getPath() == null) {
            throw new IllegalStateException("Identity provider did not return the new account reference.");
        }
        String userId = location.getPath().substring(location.getPath().lastIndexOf('/') + 1);
        try {
            http.put()
                    .uri(baseUrl + "/admin/realms/bharat-oneid/users/{id}/reset-password", userId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("type", "password", "value", password, "temporary", false))
                    .retrieve()
                    .toBodilessEntity();
            return userId;
        } catch (RuntimeException failure) {
            deleteAccount(token, userId);
            throw failure;
        }
    }

    /**
     * The local OneID profile is managed by this app, not Keycloak. Disable
     * Keycloak's profile-completion screen in the development realm so an
     * incomplete provider-side profile cannot intercept a successful login.
     */
    public void disableLocalProfileVerification(String oneIdNumber) {
        String token = adminToken();
        String endpoint = baseUrl + "/admin/realms/bharat-oneid/authentication/required-actions/VERIFY_PROFILE";
        Map<?, ?> current = http.get()
                .uri(endpoint)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(Map.class);
        if (current == null || current.isEmpty()) {
            throw new IllegalStateException("Keycloak did not return the local profile-verification setting.");
        }
        Map<String, Object> action = new LinkedHashMap<>();
        current.forEach((key, value) -> action.put(String.valueOf(key), value));
        if (!Boolean.FALSE.equals(action.get("enabled")) || !Boolean.FALSE.equals(action.get("defaultAction"))) {
            action.put("enabled", false);
            action.put("defaultAction", false);
            http.put()
                    .uri(endpoint)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(action)
                    .retrieve()
                    .toBodilessEntity();
        }

        List<Map<String, Object>> matches = http.get()
                .uri(baseUrl + "/admin/realms/bharat-oneid/users?username=" + encode(oneIdNumber) + "&exact=true")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(List.class);
        if (matches == null || matches.isEmpty()) return;

        Map<String, Object> user = new LinkedHashMap<>(matches.get(0));
        boolean needsRepair = false;
        if (blank(user.get("email"))) {
            user.put("email", oneIdNumber.toLowerCase(java.util.Locale.ROOT) + "@example.test");
            user.put("emailVerified", true);
            needsRepair = true;
        }
        if (blank(user.get("firstName"))) {
            user.put("firstName", oneIdNumber);
            needsRepair = true;
        }
        if (blank(user.get("lastName"))) {
            user.put("lastName", "OneID Demo");
            needsRepair = true;
        }
        Object actionsValue = user.get("requiredActions");
        if (actionsValue instanceof List<?> existingActions && existingActions.contains("VERIFY_PROFILE")) {
            List<Object> remainingActions = new ArrayList<>(existingActions);
            remainingActions.removeIf("VERIFY_PROFILE"::equals);
            user.put("requiredActions", remainingActions);
            needsRepair = true;
        }
        if (needsRepair) {
            Object userId = user.get("id");
            if (!(userId instanceof String id) || id.isBlank()) {
                throw new IllegalStateException("Keycloak did not return the local OneID account reference.");
            }
            http.put()
                    .uri(baseUrl + "/admin/realms/bharat-oneid/users/{id}", id)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(user)
                    .retrieve()
                    .toBodilessEntity();
        }
    }

    /** Confirms the OIDC subject is the Keycloak user selected by the OneID form. */
    public boolean matchesOneIdSubject(String oneIdNumber, String subject) {
        String token = adminToken();
        List<Map<String, Object>> matches = http.get()
                .uri(baseUrl + "/admin/realms/bharat-oneid/users?username=" + encode(oneIdNumber) + "&exact=true")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(List.class);
        if (matches == null) return false;
        return matches.stream().anyMatch(user -> subject.equals(user.get("id")));
    }

    private static boolean blank(Object value) {
        return !(value instanceof String text) || text.isBlank();
    }

    public void deleteAccount(String userId) {
        deleteAccount(adminToken(), userId);
    }

    private void deleteAccount(String token, String userId) {
        http.delete()
                .uri(baseUrl + "/admin/realms/bharat-oneid/users/{id}", userId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .toBodilessEntity();
    }

    private String adminToken() {
        try {
            Map<?, ?> response = http.post()
                    .uri(baseUrl + "/realms/master/protocol/openid-connect/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body("grant_type=password&client_id=admin-cli&username=" + encode(adminUsername)
                            + "&password=" + encode(adminPassword))
                    .retrieve()
                    .body(Map.class);
            Object token = response == null ? null : response.get("access_token");
            if (!(token instanceof String value) || value.isBlank()) {
                throw new IllegalStateException("Identity provider did not issue an account-management token.");
            }
            return value;
        } catch (RestClientResponseException exception) {
            throw new IllegalStateException("Local account registration is unavailable. Check the Keycloak development admin settings.");
        }
    }

    private static String encode(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8);
    }
}
