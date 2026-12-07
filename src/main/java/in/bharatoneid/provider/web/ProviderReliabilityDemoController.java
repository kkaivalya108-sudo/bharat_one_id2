package in.bharatoneid.provider.web;

import in.bharatoneid.identity.application.IdentityAccountService;
import in.bharatoneid.provider.application.ResilientVerificationService;
import in.bharatoneid.provider.domain.DemoProviderScenario;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ProviderReliabilityDemoController {

    private final IdentityAccountService accounts;
    private final ResilientVerificationService verification;

    public ProviderReliabilityDemoController(IdentityAccountService accounts,
            ResilientVerificationService verification) {
        this.accounts = accounts;
        this.verification = verification;
    }

    @GetMapping("/provider-demo")
    public String page() {
        return "provider-demo";
    }

    @PostMapping("/provider-demo")
    public String run(@RequestParam DemoProviderScenario scenario,
            @AuthenticationPrincipal OidcUser user, Model model) {
        var person = accounts.find(user.getIssuer().toString(), user.getSubject());
        var result = verification.verify(person.getId(), scenario).toCompletableFuture().join();
        model.addAttribute("scenario", scenario);
        model.addAttribute("result", result);
        return "provider-demo";
    }
}
