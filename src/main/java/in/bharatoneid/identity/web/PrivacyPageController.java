package in.bharatoneid.identity.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PrivacyPageController {

    @GetMapping("/privacy")
    public String privacy() {
        return "privacy";
    }
}
