# Finding an error in the app logs: beginner guide

## What changed

Every browser or API request gets a **request ID**. The app returns that ID in the `X-Correlation-ID` response header and includes it in application log lines while handling that request. If a page shows an error, the ID helps match the browser response to the related server log entry.

Spring Boot also keeps basic **HTTP metrics**, including how many requests it handled and how long responses took. Metrics are read-only and protected by the same API audience scope used by the versioned API. The health page remains public for Docker's readiness check; detailed metrics are not public.

The ID is a random UUID. It is for finding a request in logs; it is not a password, account ID, or sign-in token.

## How to use it

1. Open a Bharat OneID page or API route.
2. If it fails, copy the `X-Correlation-ID` value from the response headers when available. The browser developer tools show response headers in the Network panel.
3. In PowerShell, from the project folder, run `docker compose logs --since=10m app` to see recent application logs.
4. Find the log line containing the same `requestId` value. Nearby lines may contain the error details. Share the request ID and relevant error lines when asking for help; do not share passwords, access tokens, or private personal data.

The app only accepts an incoming ID if it is a valid UUID. Otherwise it creates a new one. This prevents arbitrary user text from being copied into logs.

## Metrics endpoint

An approved API client can request the overall metrics list at `GET /actuator/metrics`, or a specific metric such as `GET /actuator/metrics/http.server.requests`. The request must include an unexpired bearer access token with the `oneid-api-audience` scope. A **bearer token** is a signed, short-lived credential sent in the `Authorization` request header. Do not paste a real token into a chat or save it in a shared file.

The request metric reports counts and timing measurements. Spring groups measurements by tags such as HTTP method, response status, and route pattern. A **route pattern** is the template for a URL (for example, `/programs/{programId}`), rather than a specific record ID.

## New terms

- **Observability**: clues that help someone understand what an app is doing, such as health checks, logs, and metrics.
- **Request ID / correlation ID**: a random label for one web request. The same label is placed in the response header and the log context.
- **Response header**: extra information sent alongside a web page or API response. `X-Correlation-ID` is separate from the page's visible content.
- **Log**: a timestamped message written by the running app, often used to diagnose a problem.
- **UUID**: a long, randomly generated identifier designed to be unique, such as `b240c2c1-5a4f-4ddd-906c-a5dce31f34b3`.
- **MDC**: a small per-request storage area used by the logging system to attach the correlation ID to log lines produced while that request is running.

## Files involved

- `src/main/java/in/bharatoneid/common/web/CorrelationIdFilter.java` creates or validates the ID, adds it to the response, and puts it in the request's logging context.
- `src/main/resources/application.yaml` tells the console logger to print the ID.
- `src/main/resources/application.yaml` exposes the built-in metrics endpoint.
- `src/main/java/in/bharatoneid/security/SecurityConfiguration.java` requires the API audience scope for metrics requests.
- `docs/architecture.md` records the request-correlation decision.
