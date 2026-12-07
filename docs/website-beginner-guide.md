# Bharat OneID website: beginner guide

## What changed

The root address `http://localhost:8080` shows the sign-in page. After you sign in, the page links to the browser catalog and your demo applications.

The browser pages now share a small, reusable stylesheet at `src/main/resources/static/css/site.css`. A **stylesheet** controls how HTML looks: spacing, text, colors, buttons, and how the layout adjusts on narrow screens. The stylesheet is public so the signed-out page can load its design too; it contains no account data or application logic.

The page is deliberately a demo. It uses the fictional Keycloak account `demo-citizen` and displays that account's name (if provided) and its Bharat OneID internal account ID. It does not display Keycloak's raw account reference. Never use a real identity number or real personal data here.

## Files and new terms

- `src/main/java/in/bharatoneid/web/HomeController.java` is a **controller**: Java code that receives a browser request and chooses what page to return. It passes the signed-in Keycloak account to the page.
- `src/main/resources/templates/home.html` is a **Thymeleaf template**: an HTML page with small placeholders that Spring fills in, such as the signed-in account name.
- `src/main/resources/static/css/site.css` is the shared **CSS stylesheet** for page colors, spacing, readable text, buttons, and mobile layouts. The templates link to it instead of repeating a separate style block on every page.
- `pom.xml` now includes **Thymeleaf**, which connects HTML templates to Spring, and the **OAuth2 client**, which lets the app start a safe sign-in flow with Keycloak.
- `OAuth2ClientConfiguration.java` contains the Keycloak addresses for the browser sign-in process. The browser uses `localhost:8081` to reach Keycloak; the app container uses `keycloak:8080` to reach that same service inside Docker. The app sets the trusted issuer directly instead of trying to download Keycloak's setup document during startup; this lets Spring start even if Keycloak is still booting.
- `SecurityConfiguration.java` now has two **security filter chains**. A filter chain is a set of rules checked before a request reaches the app. The API chain still requires a signed token. The browser chain supports Keycloak sign-in and the app's session.
- `docker/keycloak/realm/bharat-oneid-realm.json` defines the `bharat-oneid-web` client and the allowed return address. A **client** here means an application registered with Keycloak.

## What happens when you sign in

1. Open `http://localhost:8080`.
2. Choose **Sign in**. The app sends the browser to Keycloak at port `8081`.
3. Sign in with the fictional username `demo-citizen` and password `local-demo-change-me`.
   Keycloak checks the password and returns the browser to the app. It should not show the separate “Update Account Information” page because the app disables that profile-completion action for its local demo realm.
4. Keycloak sends the browser back to the app. This return address is called a **redirect URI**.
5. Spring checks the sign-in response and starts a temporary **session** in your browser. A session lets the app remember that you signed in, without asking for your password again on each page.
6. The home page shows the demo account name and its Bharat OneID **internal account ID**. The app uses Keycloak's subject privately to connect repeat sign-ins to the same internal account.
7. Choose **Sign out** to end that browser session.

The password is entered on Keycloak's page. Bharat OneID's Spring app does not receive or store that password. New demo accounts receive a reserved `example.test` email value inside Keycloak so the provider's built-in profile requirements are already satisfied; the app does not ask for or store an email in its own profile database.

## Start the updated page

In PowerShell, go to the project folder and run:

```powershell
docker compose up --build -d app
```

This builds and restarts only the Spring app. It leaves the PostgreSQL data and the Keycloak container in place. The app may ask you to sign in again after its restart. The demo user has the reserved example email `demo-citizen@example.test`; do not use a real email address.

Wait for the services to start, then open `http://localhost:8080`. The health check is at `http://localhost:8080/actuator/health`.

## Why the page and API have different sign-in behavior

The web page uses a browser **session** so the browser can remember the sign-in. The developer-facing API route `/api/v1/me` expects an **access token**, a signed credential that software includes when calling the API. You can use the browser website without setting up a separate API tool.

This is a local learning prototype, not a production identity website. It has no real account registration, account recovery, citizen records, or eligibility features yet.
