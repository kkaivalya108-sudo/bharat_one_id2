package in.bharatoneid.identity.web;

import in.bharatoneid.identity.application.IdentityAccountService;
import in.bharatoneid.identity.application.OneIdProfileService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class IdentityAccountPageController {

    private final IdentityAccountService accounts;
    private final OneIdProfileService profiles;

    public IdentityAccountPageController(IdentityAccountService accounts, OneIdProfileService profiles) {
        this.accounts = accounts;
        this.profiles = profiles;
    }

    @GetMapping("/account")
    public String account(@AuthenticationPrincipal OidcUser user, Model model) {
        var account = accounts.find(user.getIssuer().toString(), user.getSubject());
        populateAccount(model, account);
        model.addAttribute("profile", profiles.getOrCreate(account.getId()));
        return "account";
    }

    private void populateAccount(Model model, in.bharatoneid.identity.persistence.Person account) {
        model.addAttribute("account", account);
    }
}
