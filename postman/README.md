# Complete Postman guide for Bharat OneID

This guide explains how to import the local collection, sign in through Keycloak, and try both protected API requests. It assumes Docker Desktop is installed and the Bharat OneID services are running on your computer.

## Beginner words

- **Postman** is an app for sending requests to APIs and viewing their responses.
- An **API** is a way for one program to ask another program for information or an action.
- A **request** is the method (such as GET) plus the URL and any needed authorization.
- **GET** means “read information.” These two GET requests do not create or change data.
- An **access token** is a short-lived signed pass that Postman sends to prove you signed in.
- **OAuth 2.0** is the sign-in method Postman uses to request that token from Keycloak.
- **PKCE** (pronounced “pixie”) adds a one-time safety check to the browser sign-in flow.
- A **collection** is a saved folder of requests. This collection stores the OAuth settings once, and both requests inherit those settings.

## Before opening Postman

1. Start Docker Desktop and wait for it to finish starting.
2. In PowerShell, go to your project folder:

   ```powershell
   cd "$HOME\OneDrive\Desktop\Bharat_one_id"
   ```

3. Start or rebuild the services:

   ```powershell
   docker compose up --build -d
   ```

   Docker Compose starts the app, Keycloak (the sign-in service), and PostgreSQL (the database). If they are already running and healthy, you can leave them running.

4. Check the app at [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health). It should show `"status":"UP"`.

## Import the collection

1. Open Postman.
2. Click **Import**.
3. Choose **Files** (or **Upload Files**, depending on your Postman version).
4. Browse to the project folder, open `postman`, and select `Bharat-OneID-Local.postman_collection.json`.
5. Click **Import**. Postman should add **Bharat OneID - Local API** to the Collections sidebar.

Importing creates a new collection. It does not change requests that were already open in Postman.

## Get a fresh sign-in token

The browser demo and Postman sign-in are separate. Signing into the website does not automatically sign Postman in.

1. Select the **Bharat OneID - Local API** collection in the sidebar.
2. Open its **Authorization** tab. The collection is configured to use OAuth 2.0 Authorization Code with PKCE.
3. If you need to check the settings, they should be:

   | Setting | Value |
   |---|---|
   | Auth Type | OAuth 2.0 |
   | Grant Type | Authorization Code (With PKCE) |
   | Callback URL | `https://oauth.pstmn.io/v1/callback` |
   | Auth URL | `http://localhost:8081/realms/bharat-oneid/protocol/openid-connect/auth` |
   | Access Token URL | `http://localhost:8081/realms/bharat-oneid/protocol/openid-connect/token` |
   | Client ID | `bharat-oneid-api` |
   | Client Secret | Leave empty |
   | Code Challenge Method | SHA-256 |
   | Scope | `openid oneid-api-audience` |
   | Add authorization data to | Request Headers |

   A **scope** is a permission label in the token. `oneid-api-audience` tells Bharat OneID that the token is intended for this API.

4. Click **Get New Access Token**.
5. A Keycloak sign-in window should appear. Leave it open and sign in using the fictional local demo account:

   - Username: `demo-citizen`
   - Password: `local-demo-change-me`

6. When Postman shows the token, select **Proceed** if asked, then **Use Token**.

The collection file contains no token. Postman gets a temporary token from Keycloak on your computer. Do not copy it into messages or share it; it acts like a temporary password.

### If Postman shows a different callback URL

If you selected **Authorize using browser**, Postman may display `https://oauth.pstmn.io/v1/browser-callback`. Put the exact callback Postman displays into the Callback URL setting. The local Keycloak client is configured to accept both Postman callback addresses.

## Send the two requests

Both requests are saved in the collection and inherit its authorization settings. After selecting **Use Token**, select each request and click **Send**.

### Request 1: List the demo programs

- Request name: **GET List programs**
- Method: `GET`
- URL: `http://localhost:8080/api/v1/programs`
- Expected result: **200 OK** and a JSON list containing `demo-education-support`.

This is fictional sample catalog data. It is not an official government program and has no real eligibility rules.

### Request 2: Show your internal account reference

- Request name: **GET My OneID account**
- Method: `GET`
- URL: `http://localhost:8080/api/v1/me`
- Expected result: **200 OK** with a `personId` and an `issuer`.

The `personId` is a random internal account reference made by Bharat OneID. The issuer identifies Keycloak as the sign-in service. The response should not contain your password or access token.

## Understand common errors

| What you see | What it means | What to do |
|---|---|---|
| `200 OK` | The request worked. | Read the JSON response. |
| `401 Unauthorized` | The request did not include a valid access token, or it expired. | Open the collection's Authorization tab, get a fresh token, click **Use Token**, and resend. Make sure the request inherits authorization from the collection. |
| `403 Forbidden` | The token was accepted, but the request lacks the required API permission, or the running app has old security settings. | Confirm the scope is `openid oneid-api-audience`, then run `docker compose up --build -d` from the project folder and retry. |
| `404 Not Found` | The URL is not recognized. | Check the URL spelling and confirm the latest app is running. |
| Connection refused / site cannot be reached | The app or Keycloak is not reachable on that port. | Check Docker Desktop, run `docker compose ps`, and check the health link above. |
| `invalid_grant: Invalid refresh token` | Postman tried to reuse an old refresh token. | In the Authorization tab, open the token list and **Manage Tokens**, remove the old token, then click **Get New Access Token**. Do not click **Refresh Token**. |
| `Authentication window was closed` | The sign-in window closed before Keycloak finished signing in. | Click **Get New Access Token** again and keep the window open through login and redirect. |
| `Invalid protocol for auth URL` | The authorization URL is mistyped or has extra text. | Replace it with the exact Auth URL from the settings table. It starts with `http://`. |

### Check whether a request is sending a token

Select a request, open its **Authorization** tab, and confirm it says **Inherit auth from parent** or **OAuth 2.0** using the collection's token. Postman adds the access token to the `Authorization` request header after **Use Token**. Do not manually add a second Authorization header.

If **GET List programs** returns `200 OK` but **GET My OneID account** returns `401`, copy the `/api/v1/me` response body and share it without any token. The response body helps identify the remaining cause.

## Stop the local services

When you are finished, run this from the project folder:

```powershell
docker compose down
```

This stops the app, Keycloak, and PostgreSQL containers but keeps the local database volume. Do not use `docker compose down -v` unless you intentionally want to delete the local database data.
