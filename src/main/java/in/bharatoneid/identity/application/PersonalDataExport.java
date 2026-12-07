package in.bharatoneid.identity.application;

import in.bharatoneid.applications.application.DemoApplicationStatus;
import in.bharatoneid.eligibility.domain.EligibilityOutcome;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** A minimized, machine-readable copy of the signed-in person's local demo data. */
public record PersonalDataExport(
        String formatVersion,
        Instant generatedAt,
        String notice,
        Account account,
        DemoProfile profile,
        List<ProfileDocument> documents,
        List<DemoApplication> applications,
        List<Activity> activity) {

    public record Account(UUID accountId, Instant createdAt) {
    }

    public record DemoProfile(String displayName, String stateOrTerritory,
            java.time.LocalDate birthDate, String demoPhone,
            String district, String preferredLanguage, String casteCategory, String religion,
            Long annualHouseholdIncome, String gender, Integer ageYears, Instant updatedAt) { }

    public record ProfileDocument(UUID documentId, String category, String displayName, Instant uploadedAt) { }

    public record DemoApplication(UUID applicationId, String programName, DemoApplicationStatus status,
            Instant submittedAt, EligibilityOutcome fictionalOutcome, int rulesetVersion) {
    }

    public record Activity(Instant occurredAt, String description) {
    }
}
