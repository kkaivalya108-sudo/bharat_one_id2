# Friendly error page: beginner guide

## What changed

When a browser page cannot be found or the app has an unexpected problem, Bharat OneID now shows a simple error page instead of Spring's technical fallback page. It does not show Java stack traces or internal exception messages. The page includes a **reference ID** that can help find the matching app log.

This page does not change API errors. The versioned API continues to return its standard JSON error response.

## What to do if you see it

1. Read the message and try **Go to home** or **Browse demo programs**.
2. If the problem continues, copy the reference ID shown on the page.
3. Share the reference ID when asking for help. Do not share your password, access token, or real personal information.

The reference ID is the `X-Correlation-ID` for that request. It is safe to share for troubleshooting; it is not a login credential.

## New terms

- **Error page**: a page shown when the requested address is missing or the app cannot complete a request.
- **HTTP status**: a number the server returns with a response. For example, `404` means the page was not found; `500` means an unexpected server problem occurred.
- **Stack trace**: technical lines that show how an error traveled through the program. The app keeps these in its logs instead of showing them to a visitor.
- **Reference ID / correlation ID**: a random label that connects the browser response to the related app log line.

## Files involved

- `src/main/java/in/bharatoneid/common/web/BrowserErrorController.java` reads the error status and request ID, then chooses the safe page.
- `src/main/resources/templates/error.html` is the page the browser sees.
- `src/main/java/in/bharatoneid/common/web/CorrelationIdFilter.java` creates and returns the reference ID.
