# API errors: beginner guide

## What changed

The API now uses one standard JSON shape for common errors. A missing or invalid token, missing API permission, malformed request, invalid field, or unavailable record should return an HTTP error code plus a Problem Details response. The response tells the caller what to correct without sending internal database errors, stack traces, passwords, tokens, or submitted field values.

The website continues to use normal browser pages and is not affected by this API format.

## Example

If an access token is missing or expired, the API returns HTTP `401` with a response shaped like this:

```json
{
  "type": "about:blank",
  "title": "Unauthorized",
  "status": 401,
  "detail": "The access token is missing, expired, or invalid.",
  "instance": "/api/v1/service-applications",
  "code": "unauthorized",
  "correlationId": "c091117c-b506-4f4b-a020-81d6a243969f"
}
```

The example correlation ID is made up. Your response contains its own request ID.

## What each part means

- **HTTP status**: the three-digit result, such as `400` for a request with invalid values or `401` for an invalid sign-in token.
- **title**: a short name for the error.
- **detail**: a safe sentence describing what the caller can do.
- **instance**: the API path that returned the error.
- **code**: a stable machine-readable label, such as `invalid_request` or `forbidden`.
- **correlationId**: the request's UUID. If you ask for help, this lets a developer find the matching server log without you sharing the access token.
- **invalidParams**: on validation errors, a list of field names and reasons. The app does not include the rejected values.

The error body uses the internet standard **RFC 9457 Problem Details** format, with content type `application/problem+json`. This gives different clients a predictable way to show errors.

## Files involved

- `common/web/ApiProblemDetails.java` creates the safe response body.
- `common/web/ApiExceptionHandler.java` turns common API request errors into that response.
- `security/ApiAuthenticationFailureHandler.java` formats missing/invalid token and missing-permission errors.
- `security/SecurityConfiguration.java` connects the authentication and permission handler to the stateless API.
- `docs/openapi-v1.yaml` describes the response shape for API callers.
