package in.bharatoneid.identity.application;

import in.bharatoneid.applications.application.DemoApplicationStatus;
import in.bharatoneid.applications.application.ServiceApplicationService;
import in.bharatoneid.audit.application.AuditLogService;
import in.bharatoneid.identity.persistence.Person;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Collects only the authenticated account's minimized local demo records. */
@Service
public class PersonalDataExportService {

    private static final int PAGE_SIZE = 50;
    private static final String EXPORT_NOTICE = "Learning demo export. It contains the local account reference, "
            + "profile fields, practice applications, safe activity descriptions, and sample document labels. "
            + "The export does not include document image bytes, login credentials, access tokens, or email addresses.";

    private final ServiceApplicationService applications;
    private final AuditLogService auditLogs;
    private final OneIdProfileService profiles;
    private final OneIdDocumentService documents;

    public PersonalDataExportService(ServiceApplicationService applications, AuditLogService auditLogs,
            OneIdProfileService profiles, OneIdDocumentService documents) {
        this.applications = applications;
        this.auditLogs = auditLogs;
        this.profiles = profiles;
        this.documents = documents;
    }

    @Transactional
    public PersonalDataExport exportFor(Person person) {
        UUID personId = person.getId();
        var profile = profiles.getOrCreate(personId);
        List<PersonalDataExport.DemoApplication> applicationItems = new ArrayList<>();
        int pageNumber = 0;
        ServiceApplicationService.ApplicationPage applicationPage;
        do {
            applicationPage = applications.listPageForPerson(personId, pageNumber, PAGE_SIZE,
                    DemoApplicationStatus.ALL, null);
            applicationPage.items().stream()
                    .map(item -> new PersonalDataExport.DemoApplication(item.id(), item.programName(),
                            DemoApplicationStatus.valueOf(item.status()), item.submittedAt(),
                            item.eligibilityOutcome(), item.rulesetVersion()))
                    .forEach(applicationItems::add);
            pageNumber++;
        } while (applicationPage.hasNext());

        List<PersonalDataExport.Activity> activityItems = new ArrayList<>();
        pageNumber = 0;
        var activityPage = auditLogs.activityPage(personId, pageNumber, PAGE_SIZE);
        do {
            activityPage.items().stream()
                    .map(item -> new PersonalDataExport.Activity(item.occurredAt(), item.description()))
                    .forEach(activityItems::add);
            if (!activityPage.hasNext()) {
                break;
            }
            pageNumber++;
            activityPage = auditLogs.activityPage(personId, pageNumber, PAGE_SIZE);
        } while (true);

        return new PersonalDataExport("1.0", Instant.now(), EXPORT_NOTICE,
                new PersonalDataExport.Account(personId, person.getCreatedAt()),
                new PersonalDataExport.DemoProfile(profile.displayName(), profile.stateOrTerritory(),
                        profile.birthDate(),
                        profile.demoPhone(), profile.district(), profile.preferredLanguage(), profile.casteCategory(),
                        profile.religion(), profile.annualHouseholdIncome(), profile.gender(), profile.ageYears(), profile.updatedAt()),
                documents.list(personId).stream().map(item -> new PersonalDataExport.ProfileDocument(
                        item.id(), item.category(), item.displayName(), item.uploadedAt())).toList(),
                List.copyOf(applicationItems), List.copyOf(activityItems));
    }
}
