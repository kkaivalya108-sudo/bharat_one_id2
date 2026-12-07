package in.bharatoneid.common.web;

import java.util.List;
import java.util.Map;

import in.bharatoneid.applications.api.ServiceApplicationApiController;
import in.bharatoneid.program.api.ProgramCatalogController;
import in.bharatoneid.security.CurrentUserController;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice(assignableTypes = {
        CurrentUserController.class,
        ProgramCatalogController.class,
        ServiceApplicationApiController.class
})
public class ApiExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> handleStatus(ResponseStatusException exception,
            HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        String code = switch (status) {
            case NOT_FOUND -> "not_found";
            case UNAUTHORIZED -> "unauthorized";
            case FORBIDDEN -> "forbidden";
            case CONFLICT -> "conflict";
            default -> status.is4xxClientError() ? "request_rejected" : "server_error";
        };
        String detail = switch (status) {
            case NOT_FOUND -> "The requested resource was not found or is not available to this account.";
            case UNAUTHORIZED -> "The request does not contain a valid API identity.";
            case FORBIDDEN -> "The access token does not include the required API permission.";
            case CONFLICT -> "The request conflicts with the current record state.";
            default -> status.is4xxClientError()
                    ? "The request could not be completed. Check the address and request values."
                    : "The server could not complete the request.";
        };
        return response(ApiProblemDetails.create(status, code, detail, request));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException exception,
            HttpServletRequest request) {
        ProblemDetail problem = ApiProblemDetails.create(HttpStatus.BAD_REQUEST, "invalid_request",
                "One or more request values are missing or invalid.", request);
        List<Map<String, String>> invalidParameters = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> Map.of("name", error.getField(),
                        "reason", error.getDefaultMessage() == null ? "Invalid value" : error.getDefaultMessage()))
                .toList();
        ApiProblemDetails.addInvalidParameters(problem, invalidParameters);
        return response(problem);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingRequestHeaderException.class,
            MethodArgumentTypeMismatchException.class, RequestRejectedException.class})
    public ResponseEntity<ProblemDetail> handleMalformedRequest(Exception exception, HttpServletRequest request) {
        return response(ApiProblemDetails.create(HttpStatus.BAD_REQUEST, "invalid_request",
                "The request is malformed or is missing a required value.", request));
    }

    private ResponseEntity<ProblemDetail> response(ProblemDetail problem) {
        return ResponseEntity.status(problem.getStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }
}
