package in.bharatoneid.applications.web;

import in.bharatoneid.applications.application.ApplicationAdministrationService;
import in.bharatoneid.applications.application.ApplicationAdministrationService.ReviewDecision;
import in.bharatoneid.identity.application.IdentityAccountService;
import in.bharatoneid.program.application.ProgramAdminService;
import in.bharatoneid.program.application.ProgramCatalogService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
@RequestMapping("/admin")
public class ApplicationAdministrationPageController {

    private final ApplicationAdministrationService administration;
    private final IdentityAccountService accounts;
    private final ProgramAdminService programAdmin;
    private final ProgramCatalogService programs;

    public ApplicationAdministrationPageController(ApplicationAdministrationService administration,
            IdentityAccountService accounts, ProgramAdminService programAdmin, ProgramCatalogService programs) {
        this.administration = administration;
        this.accounts = accounts;
        this.programAdmin = programAdmin;
        this.programs = programs;
    }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("dashboard", administration.dashboard());
        model.addAttribute("programs", programs.listAllPrograms());
        model.addAttribute("states", java.util.List.of("Andhra Pradesh", "Arunachal Pradesh", "Assam", "Bihar", "Chhattisgarh", "Goa", "Gujarat", "Haryana", "Himachal Pradesh", "Jharkhand", "Karnataka", "Kerala", "Madhya Pradesh", "Maharashtra", "Manipur", "Meghalaya", "Mizoram", "Nagaland", "Odisha", "Punjab", "Rajasthan", "Sikkim", "Tamil Nadu", "Telangana", "Tripura", "Uttar Pradesh", "Uttarakhand", "West Bengal", "Andaman and Nicobar Islands", "Chandigarh", "Dadra and Nagar Haveli and Daman and Diu", "Delhi", "Jammu and Kashmir", "Ladakh", "Lakshadweep", "Puducherry"));
        return "admin-home";
    }

    @PostMapping("/programs")
    public String createProgram(@RequestParam String code, @RequestParam String name,
            @RequestParam String summary, @RequestParam String criteriaSummary,
            @RequestParam String sourceName, @RequestParam(defaultValue = "") String sourceUrl,
            @RequestParam(defaultValue = "") String eligibleState,
            @RequestParam(defaultValue = "") String minimumAge,
            @RequestParam(defaultValue = "") String maximumIncome,
            @RequestParam(defaultValue = "") String requiredCaste,
            @RequestParam(defaultValue = "") String requiredDocument,
            @AuthenticationPrincipal OidcUser user, RedirectAttributes redirectAttributes) {
        var staff = accounts.find(user.getIssuer().toString(), user.getSubject());
        programAdmin.create(staff.getId(), code, name, summary, criteriaSummary, sourceName,
                sourceUrl, eligibleState, minimumAge, maximumIncome, requiredCaste, requiredDocument);
        redirectAttributes.addFlashAttribute("programCreated", true);
        return "redirect:/admin";
    }

    @GetMapping("/applications")
    public String applications(@RequestParam(defaultValue = "ALL") String status, Model model) {
        model.addAttribute("applications", administration.listApplications(status));
        model.addAttribute("status", status);
        return "admin-applications";
    }

    @GetMapping("/applications/{applicationId}")
    public String applicationDetails(@PathVariable UUID applicationId,
            @RequestParam(required = false) String reviewed, Model model) {
        model.addAttribute("details", administration.details(applicationId));
        model.addAttribute("decisions", ReviewDecision.values());
        model.addAttribute("reviewed", reviewed != null);
        return "admin-application-details";
    }

    @PostMapping("/applications/{applicationId}/review")
    public String review(@PathVariable UUID applicationId,
            @RequestParam ReviewDecision decision,
            @AuthenticationPrincipal OidcUser user,
            RedirectAttributes redirectAttributes) {
        var staffAccount = accounts.find(user.getIssuer().toString(), user.getSubject());
        administration.review(applicationId, staffAccount.getId(), decision);
        redirectAttributes.addAttribute("reviewed", "true");
        return "redirect:/admin/applications/" + applicationId;
    }
}
