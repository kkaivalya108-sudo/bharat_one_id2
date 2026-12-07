package in.bharatoneid.audit.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AccountActivityPageController {
    @GetMapping("/activity")
    public String activity() { return "redirect:/applications"; }
}
