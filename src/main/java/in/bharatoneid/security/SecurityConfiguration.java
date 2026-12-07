package in.bharatoneid.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import in.bharatoneid.identity.application.IdentityLoginSuccessHandler;

@Configuration
public class SecurityConfiguration {

    @Bean
    OAuth2AuthorizationRequestResolver oneIdAuthorizationRequestResolver(
            ClientRegistrationRepository registrations) {
        return new OneIdAuthorizationRequestResolver(registrations);
    }

    @Bean
    @Order(1)
    SecurityFilterChain apiSecurityFilterChain(HttpSecurity http,
            ApiAuthenticationFailureHandler apiAuthenticationFailureHandler,
            KeycloakRoleAuthorities keycloakRoleAuthorities) throws Exception {
        http
                .securityMatcher("/api/**", "/actuator/**")
                // This API accepts bearer tokens and does not use browser login cookies.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/metrics", "/actuator/metrics/**")
                        .hasAuthority("SCOPE_oneid-api-audience")
                        .requestMatchers(HttpMethod.GET, "/api/v1/me/activity")
                        .hasAuthority("SCOPE_oneid-api-audience")
                        .requestMatchers(HttpMethod.GET, "/api/v1/me/export")
                        .hasAuthority("SCOPE_oneid-api-audience")
                        .requestMatchers(HttpMethod.GET, "/api/v1/me", "/api/v1/programs")
                        .hasAuthority("SCOPE_oneid-api-audience")
                        .requestMatchers("/api/v1/service-applications/**")
                        .hasAuthority("SCOPE_oneid-api-audience")
                        // New routes stay closed until they are deliberately protected.
                        .anyRequest().denyAll())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(apiAuthenticationFailureHandler)
                        .accessDeniedHandler(apiAuthenticationFailureHandler))
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(jwt -> jwt
                        .jwtAuthenticationConverter(keycloakRoleAuthorities.jwtAuthenticationConverter())));

        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain browserSecurityFilterChain(HttpSecurity http,
            IdentityLoginSuccessHandler identityLoginSuccessHandler,
            KeycloakRoleAuthorities keycloakRoleAuthorities,
            OAuth2AuthorizationRequestResolver oneIdAuthorizationRequestResolver) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/", "/login", "/login/**", "/signup", "/signup/**", "/hardware-demo", "/error", "/css/**", "/js/**", "/privacy").permitAll()
                        .requestMatchers("/admin/**").hasRole("ONEID_ADMIN")
                        .anyRequest().authenticated())
                .oauth2Login(oauth2 -> oauth2
                        .loginPage("/login")
                        .authorizationEndpoint(endpoint -> endpoint.authorizationRequestResolver(oneIdAuthorizationRequestResolver))
                        .userInfoEndpoint(userInfo -> userInfo.userAuthoritiesMapper(keycloakRoleAuthorities))
                        .successHandler(identityLoginSuccessHandler))
                .logout(logout -> logout.logoutSuccessUrl("/"));

        return http.build();
    }
}
