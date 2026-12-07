package in.bharatoneid.program.application;

import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import in.bharatoneid.audit.application.AuditLogService;
import in.bharatoneid.identity.application.OneIdDocumentService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProgramAdminService {
    private final JdbcTemplate jdbc;
    private final AuditLogService audit;

    public ProgramAdminService(JdbcTemplate jdbc, AuditLogService audit) { this.jdbc = jdbc; this.audit = audit; }

    @Transactional
    public UUID create(UUID staffId, String code, String name, String summary, String criteriaSummary,
            String sourceName, String sourceUrl, String eligibleState, String minimumAge, String maximumIncome,
            String requiredCaste, String requiredDocument) {
        String safeCode = code == null ? "" : code.strip().toLowerCase(Locale.ROOT);
        String safeName = clean(name, 160, "Program name", true);
        String safeSummary = clean(summary, 1000, "Program summary", true);
        String safeCriteria = clean(criteriaSummary, 1000, "Eligibility criteria", true);
        String safeSource = clean(sourceName, 120, "Criteria source name", true);
        String safeUrl = clean(sourceUrl, 1000, "Criteria source link", false);
        if (!safeCode.matches("[a-z0-9]+(?:-[a-z0-9]+){0,7}") || safeCode.length() > 80) throw bad("Use a short program code with lowercase letters, numbers, and hyphens");
        if (safeUrl.isBlank()) throw bad("An official criteria source link is required");
        try { if (!"https".equalsIgnoreCase(URI.create(safeUrl).getScheme()) || URI.create(safeUrl).getHost() == null) throw bad("Criteria links must use a valid HTTPS URL"); }
        catch (IllegalArgumentException e) { throw bad("Enter a valid HTTPS criteria link"); }
        Integer age = parseInt(minimumAge, 0, 120, "Minimum age");
        String state = optionalState(eligibleState);
        Long income = parseLong(maximumIncome, 0, 1_000_000_000L, "Maximum annual household income");
        String caste = optionalChoice(requiredCaste, Set.of("GENERAL", "OBC", "SC", "ST", "OTHER"), "caste category");
        String document = optionalChoice(requiredDocument, OneIdDocumentService.CATEGORIES, "document type");
        if (state == null && age == null && income == null && caste == null && document == null) {
            throw bad("Add at least one supported requirement so the app can check eligibility before application");
        }
        UUID programId = UUID.randomUUID();
        UUID rulesetId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        try {
            jdbc.update("INSERT INTO programs (id, code, name, summary, status, criteria_version, created_at) VALUES (?, ?, ?, ?, 'ACTIVE', 1, ?)",
                    programId, safeCode, safeName, safeSummary, now);
            jdbc.update("INSERT INTO program_criteria (program_id, min_age_years, eligible_state_or_territory, max_annual_income, required_caste_category, required_document_category, criteria_summary, source_name, source_url, version, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?)",
                    programId, age, state, income, caste, document, safeCriteria, safeSource, safeUrl, now);
            jdbc.update("INSERT INTO eligibility_rulesets (id, program_id, version, description, effective_from) VALUES (?, ?, 1, ?, ?)",
                    rulesetId, programId, safeCriteria.substring(0, Math.min(300, safeCriteria.length())), now);
            audit.programCreated(staffId, programId);
            return programId;
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That program code is already in use");
        }
    }

    private static String clean(String value, int max, String label, boolean required) {
        String safe = value == null ? "" : value.strip();
        if (required && safe.isBlank()) throw bad(label + " is required");
        if (safe.length() > max) throw bad(label + " must be " + max + " characters or fewer");
        return safe;
    }
    private static Integer parseInt(String value, int min, int max, String label) {
        if (value == null || value.isBlank()) return null;
        try { int n = Integer.parseInt(value); if (n < min || n > max) throw new NumberFormatException(); return n; }
        catch (NumberFormatException e) { throw bad(label + " must be from " + min + " to " + max); }
    }
    private static Long parseLong(String value, long min, long max, String label) {
        if (value == null || value.isBlank()) return null;
        try { long n = Long.parseLong(value); if (n < min || n > max) throw new NumberFormatException(); return n; }
        catch (NumberFormatException e) { throw bad(label + " must be from " + min + " to " + max); }
    }
    private static String optionalChoice(String value, Set<String> choices, String label) {
        String safe = value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
        if (!safe.isBlank() && !choices.contains(safe)) throw bad("Choose a supported " + label);
        return safe.isBlank() ? null : safe;
    }
    private static String optionalState(String value) {
        String safe = clean(value, 100, "State or union territory", false);
        return safe.isBlank() ? null : safe;
    }
    private static ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
}
