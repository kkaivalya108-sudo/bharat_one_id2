# Application API: beginner guide

## What is an API?

An **API** is a way for one program to ask another program to do something. Bharat OneID's browser pages already use the same application services. The new versioned API lets another approved screen, such as a future phone app, list, create, view, and withdraw the same practice records.

These routes require a valid Keycloak access token with the `oneid-api-audience` permission. You do not need this API to use the website. The API only handles fictional demo applications and is not connected to any real public service.

## Available actions

| Method and address | What it does |
|---|---|
| `GET /api/v1/service-applications` | Lists a page of practice records belonging to the signed-in account; optional status and program filters can narrow the list |
| `POST /api/v1/service-applications` | Creates a practice record using fictional answers |
| `GET /api/v1/service-applications/{applicationId}` | Shows one of that account's records and its history |
| `POST /api/v1/service-applications/{applicationId}/withdraw` | Adds a withdrawal event to one of that account's records |
| `GET /api/v1/me/activity` | Lists safe descriptions and dates for the signed-in account's own activity |
| `GET /api/v1/me` | Shows the signed-in person's own local reference and fictional OneID profile |

The `{applicationId}` section is replaced with the UUID of the record. The server checks both that ID and the account from the token, so knowing another person's UUID does not grant access.

## Creating a demo record

The create action needs two pieces:

1. A request header named `Idempotency-Key` containing a UUID. This unique label prevents an accidental retry from creating a second copy. Reuse the same key only when retrying that same submission.
2. A JSON body containing the fictional program UUID and a required acknowledgement. The app reads the imaginary yes/no answers from your saved OneID demo profile.

The shape of the JSON body looks like this. Replace the program UUID with the ID returned from `GET /api/v1/programs`; the example answers below are invented:

```json
{
  "programId": "f04c2567-9dfd-4f70-99da-686aa1e7a303",
  "demoAcknowledged": true
}
```

Update those sample answers first at `/profile`. `docs/openapi-v1.yaml` is the machine-readable OpenAPI description of the routes, data shapes, permission requirement, and response codes. **OpenAPI** is a standard format for describing an API. No separate API testing application is needed to use the browser website.

## How list pages work

The list action returns at most 20 records by default. Add `?page=0&size=20` to request the first page explicitly. Page numbers start at zero, so page `0` is the first page, page `1` is the second, and so on. The largest allowed `size` is 50. Add `status=SUBMITTED` or `status=WITHDRAWN` to show only records with that current demo status; leave it out or use `status=ALL` to see every status. Add `programId=<uuid>` to show records for one program. You can combine them, for example `?status=WITHDRAWN&programId=<uuid>`. Replace `<uuid>` with a program ID from the program catalog. A request with a negative page, an unknown status, a malformed UUID, or a size outside `1` to `50` gets a `400` error.

The response includes an `items` list and page information such as the total number of records and whether another page exists. The records are ordered newest first. Each page contains records only for the signed-in account. Status filters include `SUBMITTED`, `NEEDS_INFORMATION`, `APPROVED`, `DECLINED`, and `WITHDRAWN`.

## Important response codes

- `200 OK`: the information was returned successfully.
- `201 Created`: a practice record was created. The response includes its ID and a `Location` header linking to it.
- `204 No Content`: withdrawal was recorded (or had already been recorded), so there is no response body.
- `400 Bad Request`: the request is malformed or missing required values.
- `401 Unauthorized`: an access token is missing, expired, or invalid.
- `403 Forbidden`: the token does not have the API permission.
- `404 Not Found`: the program/application does not exist, is inactive, or does not belong to the signed-in account.

## New terms

- **Versioned route**: `/api/v1` means the API's first published shape. Later incompatible changes can be introduced under a new version.
- **Bearer token**: a short-lived access token sent with a request to prove that it is authenticated. Treat it like a password and never share it.
- **Scope**: a permission recorded in the access token. This API needs `oneid-api-audience`.
- **JSON**: a text format for structured data, using names and values inside braces.
- **Request header**: small extra information sent alongside the request, such as the retry key.
- **Response code**: a number that summarizes whether the server completed the request.

## Files

- `applications/api/ServiceApplicationApiController.java` defines the four API actions and maps them to the existing application services.
- `security/SecurityConfiguration.java` requires the existing API permission for every application API route.
- `docs/openapi-v1.yaml` describes the public request and response shapes in OpenAPI format.
- `applications/application/ServiceApplicationService.java` owns the business steps and account ownership checks shared with the browser pages.
