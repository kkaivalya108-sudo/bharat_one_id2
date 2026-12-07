package in.bharatoneid.applications.web;

import in.bharatoneid.applications.application.ServiceApplicationService;
import in.bharatoneid.applications.application.DemoApplicationStatus;
import in.bharatoneid.identity.application.IdentityAccountService;
import in.bharatoneid.identity.application.OneIdProfileService;
import in.bharatoneid.program.application.ProgramEligibilityService;
import in.bharatoneid.identity.persistence.Person;
import in.bharatoneid.program.application.ProgramCatalogService;
import java.util.UUID;
import java.util.ArrayList;
import java.util.Comparator;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ApplicationPageController {

    private static final int APPLICATIONS_PAGE_SIZE = 10;

    private final ProgramCatalogService programs;
    private final IdentityAccountService accounts;
    private final ServiceApplicationService applications;
    private final OneIdProfileService profiles;
    private final ProgramEligibilityService programEligibility;
    private final in.bharatoneid.identity.application.OneIdDocumentService documents;

    public ApplicationPageController(ProgramCatalogService programs, IdentityAccountService accounts,
            ServiceApplicationService applications, OneIdProfileService profiles,
            ProgramEligibilityService programEligibility,
            in.bharatoneid.identity.application.OneIdDocumentService documents) {
        this.programs = programs;
        this.accounts = accounts;
        this.applications = applications;
        this.profiles = profiles;
        this.programEligibility = programEligibility;
        this.documents = documents;
    }

    @GetMapping("/programs/{programId}")
    public String programDetails(@PathVariable UUID programId,
            @RequestParam(required = false) String error,
            @AuthenticationPrincipal OidcUser user, Model model) {
        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        var profile = profiles.getOrCreate(person.getId());
        var program = programs.findActiveProgram(programId);
        model.addAttribute("program", program);
        model.addAttribute("assessment", programEligibility.assess(program, profile));
        model.addAttribute("error", error);
        model.addAttribute("idempotencyKey", UUID.randomUUID());
        return "program-details";
    }

    @PostMapping("/programs/{programId}/applications")
    public String submitDemoApplication(@PathVariable UUID programId,
            @RequestParam(defaultValue = "false") boolean demoAcknowledged,
            @RequestParam UUID idempotencyKey,
            @AuthenticationPrincipal OidcUser user) {
        if (!demoAcknowledged) {
            return "redirect:/programs/" + programId + "?error=acknowledgement-required";
        }
        Person person = accounts.find(user.getIssuer().toString(), user.getSubject());
        var application = applications.submitDemoApplication(person.getId(), programId,
                profiles.eligibilityAnswers(person.getId()), idempotencyKey);
        return "redirect:/applications/" + application.getId() + "?submitted";
    }

    @GetMapping("/applications")
    public String myApplications(@AuthenticationPrincipal OidcUser user,
            @RequestParam(required = false) String submitted,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "ALL") DemoApplicationStatus status,
            @RequestParam(required = false) UUID programId, Model model) {
        Person person = accounts.find(user.getIssuer().toString(), user.getSubject());
        var applicationPage = applications.listPageForPerson(person.getId(), Math.max(0, page),
                APPLICATIONS_PAGE_SIZE, status, programId);
        if (applicationPage.totalPages() > 0 && applicationPage.page() >= applicationPage.totalPages()) {
            applicationPage = applications.listPageForPerson(person.getId(), applicationPage.totalPages() - 1,
                    APPLICATIONS_PAGE_SIZE, status, programId);
        }
        model.addAttribute("applications", applicationPage.items());
        model.addAttribute("page", applicationPage.page());
        model.addAttribute("totalPages", applicationPage.totalPages());
        model.addAttribute("totalItems", applicationPage.totalItems());
        model.addAttribute("hasNext", applicationPage.hasNext());
        model.addAttribute("hasPrevious", applicationPage.hasPrevious());
        model.addAttribute("status", status.name());
        model.addAttribute("programs", programs.listActivePrograms());
        model.addAttribute("selectedProgramId", programId == null ? "" : programId.toString());
        model.addAttribute("submitted", submitted != null);
        var profile = profiles.getOrCreate(person.getId());
        var profileDocuments = documents.list(person.getId());
        var timeline = new ArrayList<TimelineItem>();
        timeline.add(new TimelineItem(person.getCreatedAt(), "OneID account created", "Your local OneID reference is ready.", "/profile"));
        timeline.add(new TimelineItem(profile.updatedAt(), "OneID profile saved", "Your latest profile details are available for programme checks.", "/profile"));
        profileDocuments.forEach(document -> timeline.add(new TimelineItem(document.uploadedAt(), "Profile document added",
                document.category().replace('_', ' ').toLowerCase(), "/profile")));
        for (var application : applications.listForPerson(person.getId())) {
            for (var event : applications.detailsForPerson(application.id(), person.getId()).history()) {
                timeline.add(new TimelineItem(event.occurredAt(), application.programName(), event.description(), "/applications/" + application.id()));
            }
        }
        timeline.sort(Comparator.comparing(TimelineItem::occurredAt).reversed());
        model.addAttribute("timeline", timeline);
        model.addAttribute("timelineDocumentCount", profileDocuments.size());
        model.addAttribute("timelineIncomeAdded", profile.annualHouseholdIncome() != null);
        model.addAttribute("timelineBirthDateAdded", profile.birthDate() != null);
        return "applications";
    }

    @GetMapping("/applications/{applicationId}")
    public String applicationDetails(@PathVariable UUID applicationId,
            @AuthenticationPrincipal OidcUser user,
            @RequestParam(required = false) String submitted,
            @RequestParam(required = false) String withdrawn,
            @RequestParam(defaultValue = "0") int returnPage,
            @RequestParam(defaultValue = "ALL") DemoApplicationStatus returnStatus,
            @RequestParam(required = false) UUID returnProgramId, Model model) {
        Person person = accounts.find(user.getIssuer().toString(), user.getSubject());
        model.addAttribute("demoApplication", applications.detailsForPerson(applicationId, person.getId()));
        model.addAttribute("submitted", submitted != null);
        model.addAttribute("withdrawn", withdrawn != null);
        model.addAttribute("returnPage", Math.max(0, returnPage));
        model.addAttribute("returnStatus", returnStatus.name());
        model.addAttribute("returnProgramId", returnProgramId);
        return "application-details";
    }

    @PostMapping("/applications/{applicationId}/withdraw")
    public String withdrawDemoApplication(@PathVariable UUID applicationId,
            @AuthenticationPrincipal OidcUser user,
            @RequestParam(defaultValue = "0") int returnPage,
            @RequestParam(defaultValue = "ALL") DemoApplicationStatus returnStatus,
            @RequestParam(required = false) UUID returnProgramId,
            RedirectAttributes redirectAttributes) {
        Person person = accounts.find(user.getIssuer().toString(), user.getSubject());
        applications.withdrawDemoApplication(applicationId, person.getId());
        redirectAttributes.addAttribute("withdrawn", "true");
        redirectAttributes.addAttribute("returnPage", Math.max(0, returnPage));
        redirectAttributes.addAttribute("returnStatus", returnStatus);
        if (returnProgramId != null) {
            redirectAttributes.addAttribute("returnProgramId", returnProgramId);
        }
        return "redirect:/applications/" + applicationId;
    }

    @PostMapping("/applications/{applicationId}/information-provided")
    public String confirmInformationProvided(@PathVariable UUID applicationId,
            @AuthenticationPrincipal OidcUser user) {
        Person person = accounts.find(user.getIssuer().toString(), user.getSubject());
        applications.confirmDemoInformationProvided(applicationId, person.getId());
        return "redirect:/applications/" + applicationId;
    }

    public record TimelineItem(java.time.Instant occurredAt, String title, String description, String href) { }
}
