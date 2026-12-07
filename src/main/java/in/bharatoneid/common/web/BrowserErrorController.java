package in.bharatoneid.common.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

/** Renders a safe, helpful page for browser errors without showing stack traces. */
@Controller
public class BrowserErrorController implements ErrorController {

    @RequestMapping("/error")
    public String error(HttpServletRequest request, HttpServletResponse response, Model model) {
        Object statusAttribute = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = statusAttribute instanceof Integer code ? code : response.getStatus();
        if (status < 400) {
            status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
        }

        model.addAttribute("status", status);
        model.addAttribute("notFound", status == HttpServletResponse.SC_NOT_FOUND);
        model.addAttribute("requestId", response.getHeader(CorrelationIdFilter.HEADER_NAME));
        return "error";
    }
}
