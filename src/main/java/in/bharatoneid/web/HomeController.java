package in.bharatoneid.web;

import in.bharatoneid.applications.application.ServiceApplicationService;
import in.bharatoneid.identity.application.IdentityAccountService;
import in.bharatoneid.identity.application.OneIdDocumentService;
import in.bharatoneid.identity.application.OneIdProfileService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final IdentityAccountService accounts;
    private final OneIdProfileService profiles;
    private final ServiceApplicationService applications;
    private final OneIdDocumentService documents;

    public HomeController(IdentityAccountService accounts, OneIdProfileService profiles,
            ServiceApplicationService applications, OneIdDocumentService documents) {
        this.accounts = accounts;
        this.profiles = profiles;
        this.applications = applications;
        this.documents = documents;
    }

    @GetMapping("/")
    public String home(@AuthenticationPrincipal OidcUser user, Model model) {
        model.addAttribute("user", user);
        if (user != null) {
            var person = accounts.find(user.getIssuer().toString(), user.getSubject());
            model.addAttribute("person", person);
            var profile = profiles.getOrCreate(person.getId());
            var personApplications = applications.listForPerson(person.getId());
            model.addAttribute("profile", profile);
            model.addAttribute("recentApplications", personApplications.stream().limit(3).toList());
            model.addAttribute("applicationCount", personApplications.size());
            model.addAttribute("documentCount", documents.list(person.getId()).size());
        }
        return "home";
    }
}
