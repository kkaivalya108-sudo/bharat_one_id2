package in.bharatoneid.identity.application;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import in.bharatoneid.audit.application.AuditLogService;
import in.bharatoneid.eligibility.domain.DemoEligibilityAnswers;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OneIdProfileService {

    private final JdbcTemplate jdbc;
    private final AuditLogService auditLog;

    public OneIdProfileService(JdbcTemplate jdbc, AuditLogService auditLog) {
        this.jdbc = jdbc;
        this.auditLog = auditLog;
    }

    @Transactional
    public DemoProfile getOrCreate(UUID personId) {
        jdbc.update("INSERT INTO oneid_profiles (person_id, display_name) VALUES (?, 'Demo Citizen') ON CONFLICT (person_id) DO NOTHING", personId);
        return find(personId);
    }

    @Transactional(readOnly = true)
    public DemoProfile find(UUID personId) {
        List<DemoProfile> profiles = jdbc.query("""
                SELECT person_id, display_name, state_or_territory, birth_date, demo_phone, district,
                       preferred_language, caste_category, religion, annual_household_income,
                       gender, updated_at
                FROM oneid_profiles WHERE person_id = ?
                """, (rs, row) -> new DemoProfile(rs.getObject("person_id", UUID.class),
                rs.getString("display_name"), rs.getString("state_or_territory"),
                rs.getObject("birth_date", LocalDate.class), rs.getString("demo_phone"),
                rs.getString("district"), rs.getString("preferred_language"),
                rs.getString("caste_category"), rs.getString("religion"),
                rs.getObject("annual_household_income", Long.class), rs.getString("gender"),
                rs.getTimestamp("updated_at").toInstant()), personId);
        if (profiles.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "OneID profile was not found");
        return profiles.get(0);
    }

    @Transactional
    public DemoProfile update(UUID personId, String displayName, String stateOrTerritory,
            String gender, String birthDate,
            String demoPhone, String district, String preferredLanguage, String casteCategory,
            String religion, String annualHouseholdIncome) {
        String safeName = displayName == null ? "" : displayName.strip();
        String safeState = requiredBounded(stateOrTerritory, 100, "State or union territory");
        String safeGender = option(gender, Set.of("MALE", "FEMALE", "TRANSGENDER"), "gender");
        if (safeName.isBlank() || safeName.length() > 80) throw badRequest("Enter a display name between 1 and 80 characters");
        LocalDate safeBirthDate = parseBirthDate(birthDate);
        String safePhone = digits(demoPhone, 4, "Contact sample fragment");
        String safeDistrict = requiredBounded(district, 80, "District");
        String safeLanguage = requiredBounded(preferredLanguage, 40, "Mother tongue language");
        String safeCaste = option(casteCategory, Set.of("GENERAL", "OBC", "SC", "ST", "OTHER"), "caste category");
        String safeReligion = option(religion, Set.of("HINDU", "MUSLIM", "CHRISTIAN", "SIKH", "BUDDHIST", "JAIN", "OTHER"), "religion");
        Long safeIncome = income(annualHouseholdIncome);
        getOrCreate(personId);
        jdbc.update("""
                UPDATE oneid_profiles
                SET display_name = ?, state_or_territory = ?, gender = ?,
                    birth_date = ?, demo_phone = ?, district = ?,
                    preferred_language = ?, caste_category = ?, religion = ?, annual_household_income = ?,
                    updated_at = ?, version = version + 1
                WHERE person_id = ?
                """, safeName, safeState, safeGender, safeBirthDate,
                safePhone, safeDistrict, safeLanguage, safeCaste, safeReligion, safeIncome,
                OffsetDateTime.now(ZoneOffset.UTC), personId);
        auditLog.demoProfileUpdated(personId);
        return find(personId);
    }

    public DemoEligibilityAnswers eligibilityAnswers(UUID personId) {
        return new DemoEligibilityAnswers(true, true);
    }

    private static LocalDate parseBirthDate(String value) {
        if (value == null || value.isBlank()) throw badRequest("Date of birth is required");
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.isAfter(LocalDate.now(ZoneId.of("Asia/Kolkata")))) throw new DateTimeParseException("future", value, 0);
            return date;
        } catch (DateTimeParseException e) {
            throw badRequest("Enter a valid date of birth that is not in the future");
        }
    }
    private static Long income(String value) {
        if (value == null || value.isBlank()) throw badRequest("Annual household income is required");
        try {
            long amount = Long.parseLong(value.strip());
            if (amount < 0 || amount > 1_000_000_000L) throw new NumberFormatException();
            return amount;
        } catch (NumberFormatException e) {
            throw badRequest("Annual household income must be between 0 and 1,000,000,000");
        }
    }
    private static String digits(String value, int max, String field) {
        String safe = value == null ? "" : value.strip();
        if (!safe.matches("[0-9]{0," + max + "}")) throw badRequest(field + " can contain at most " + max + " digits");
        return safe;
    }
    private static String bounded(String value, int max, String field) {
        String safe = value == null ? "" : value.strip();
        if (safe.length() > max) throw badRequest(field + " must be " + max + " characters or fewer");
        return safe;
    }
    private static String requiredBounded(String value, int max, String field) {
        String safe = bounded(value, max, field);
        if (safe.isBlank()) throw badRequest(field + " is required");
        return safe;
    }
    private static String option(String value, Set<String> allowed, String field) {
        String safe = value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
        if (safe.isBlank()) throw badRequest("Choose a " + field);
        if (!allowed.contains(safe)) throw badRequest("Choose a listed " + field);
        return safe;
    }
    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    public record DemoProfile(UUID personId, String displayName, String stateOrTerritory,
            LocalDate birthDate, String demoPhone, String district, String preferredLanguage, String casteCategory,
            String religion, Long annualHouseholdIncome, String gender, Instant updatedAt) {
        public String oneIdNumber() { return "BOI-" + personId.toString().replace("-", "").toUpperCase(Locale.ROOT); }
        public Integer ageYears() {
            return birthDate == null ? null : java.time.Period.between(birthDate, LocalDate.now(ZoneId.of("Asia/Kolkata"))).getYears();
        }
    }
}
