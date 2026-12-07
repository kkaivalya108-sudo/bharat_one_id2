package in.bharatoneid.program.web;

import in.bharatoneid.program.application.ProgramCatalogService;
import in.bharatoneid.program.application.ProgramEligibilityService;
import in.bharatoneid.identity.application.IdentityAccountService;
import in.bharatoneid.identity.application.OneIdProfileService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ProgramPageController {

    private final ProgramCatalogService catalog;
    private final IdentityAccountService accounts;
    private final OneIdProfileService profiles;
    private final ProgramEligibilityService eligibility;

    public ProgramPageController(ProgramCatalogService catalog, IdentityAccountService accounts,
            OneIdProfileService profiles, ProgramEligibilityService eligibility) {
        this.catalog = catalog;
        this.accounts = accounts;
        this.profiles = profiles;
        this.eligibility = eligibility;
    }

    @GetMapping("/programs")
    public String programs(@RequestParam(defaultValue = "") String q,
            @AuthenticationPrincipal OidcUser user, Model model) {
        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        var profile = profiles.getOrCreate(person.getId());
        var cards = catalog.searchActivePrograms(q).stream()
                .map(program -> new ProgramCard(program, eligibility.assess(program, profile))).toList();
        model.addAttribute("programCards", cards);
        model.addAttribute("searchQuery", q.strip());
        return "programs";
    }

    public record ProgramCard(in.bharatoneid.program.persistence.Program program,
            ProgramEligibilityService.Assessment assessment) { }
}
