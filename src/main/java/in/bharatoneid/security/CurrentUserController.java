package in.bharatoneid.security;

import java.util.UUID;

import in.bharatoneid.identity.application.IdentityAccountService;
import in.bharatoneid.identity.application.OneIdProfileService;
import in.bharatoneid.identity.persistence.Person;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/me")
public class CurrentUserController {

    private final IdentityAccountService accounts;
    private final OneIdProfileService profiles;

    public CurrentUserController(IdentityAccountService accounts, OneIdProfileService profiles) {
        this.accounts = accounts;
        this.profiles = profiles;
    }

    @GetMapping
    public CurrentUserResponse currentUser(@AuthenticationPrincipal Jwt token) {
        if (token.getSubject() == null || token.getIssuer() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Access token is missing required identity claims");
        }
        Person person = accounts.findOrCreate(token.getIssuer().toString(), token.getSubject());
        var profile = profiles.find(person.getId());
        return new CurrentUserResponse(person.getId(), person.getIdentityIssuer(),
                new ProfileResponse(profile.displayName(), profile.stateOrTerritory(), profile.birthDate(), profile.demoPhone(),
                        profile.district(), profile.preferredLanguage(), profile.casteCategory(),
                        profile.religion(), profile.annualHouseholdIncome(), profile.gender(), profile.ageYears(), profile.updatedAt()));
    }

    public record CurrentUserResponse(UUID personId, String issuer, ProfileResponse profile) {
    }

    public record ProfileResponse(String displayName, String stateOrTerritory,
            java.time.LocalDate birthDate, String demoPhone,
            String district, String preferredLanguage, String casteCategory, String religion,
            Long annualHouseholdIncome, String gender, Integer ageYears, java.time.Instant updatedAt) {
    }
}
