package in.bharatoneid.security;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;

@Configuration
public class OAuth2ClientConfiguration {

    private static final String ISSUER = "http://localhost:8081/realms/bharat-oneid";
    private static final String INTERNAL_KEYCLOAK = "http://keycloak:8080/realms/bharat-oneid/protocol/openid-connect";

    @Bean
    ClientRegistrationRepository clientRegistrationRepository() {
        ClientRegistration keycloak = ClientRegistration.withRegistrationId("keycloak")
                .clientId("bharat-oneid-web")
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope(List.of("openid", "oneid-api-audience"))
                .authorizationUri(ISSUER + "/protocol/openid-connect/auth")
                .tokenUri(INTERNAL_KEYCLOAK + "/token")
                .userInfoUri(INTERNAL_KEYCLOAK + "/userinfo")
                .jwkSetUri(INTERNAL_KEYCLOAK + "/certs")
                .userNameAttributeName("sub")
                .issuerUri(ISSUER)
                .clientSettings(ClientRegistration.ClientSettings.builder().requireProofKey(true).build())
                .build();

        return new InMemoryClientRegistrationRepository(keycloak);
    }
}
