package in.bharatoneid.common.web;

import java.net.URI;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

/** Creates small RFC 9457 responses without copying internal exception details to the caller. */
public final class ApiProblemDetails {

    private ApiProblemDetails() {
    }

    public static ProblemDetail create(HttpStatusCode status, String code, String detail,
            HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("about:blank"));
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("code", code);
        String correlationId = request.getHeader("X-Correlation-ID");
        if (correlationId != null && !correlationId.isBlank()) {
            problem.setProperty("correlationId", correlationId);
        }
        return problem;
    }

    public static void addInvalidParameters(ProblemDetail problem, List<Map<String, String>> invalidParameters) {
        if (!invalidParameters.isEmpty()) {
            problem.setProperty("invalidParams", invalidParameters);
        }
    }
}
