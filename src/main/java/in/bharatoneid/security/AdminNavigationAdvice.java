package in.bharatoneid.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import jakarta.servlet.http.HttpServletRequest;

@ControllerAdvice(annotations = Controller.class)
public class AdminNavigationAdvice {

    @ModelAttribute
    public void addAdminNavigationFlag(Model model, Authentication authentication, HttpServletRequest request) {
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ONEID_ADMIN"));
        boolean isSignedIn = authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
        model.addAttribute("isOneIdAdmin", isAdmin);
        model.addAttribute("isSignedIn", isSignedIn);
        model.addAttribute("currentPath", request.getRequestURI());
    }
}
