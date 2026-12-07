# Sign in to the local demo

## What sign-in does

Bharat OneID uses Keycloak as its local **identity provider**—a separate service that checks your demo username and password. When sign-in succeeds, Keycloak tells the Spring Boot app that you are signed in. The app stores a small internal account reference, but it does not receive or save your password.

## Sign in

1. Start the project with `docker compose up --build -d`.
2. Open `http://localhost:8080` and select **Sign in with Keycloak**.
3. Use the fictional local account `demo-citizen` and password `local-demo-change-me`.
4. Keycloak sends you back to the Bharat OneID website. The home page shows your internal account ID.
5. Choose **Sign out** when you want to end the browser session.

The app disables Keycloak's profile-completion prompt in the local demo realm before starting sign-in. The app owns the demo profile, so Keycloak should only check the password and return to the website.

## Beginner terms

- **Authentication** means checking who is signing in.
- **Authorization** means checking what a signed-in person is allowed to do.
- **Identity provider** is the separate service that manages sign-in. Here that service is Keycloak.
- **Browser session** is a temporary sign-in record that lets the app remember you between page visits.
- **Redirect address** is the page Keycloak returns you to after sign-in.
- **Access token** is a short-lived signed credential used by software when calling a protected API. The browser pages use a session; no API tool is needed to use the demo website.

## Local development details

The Keycloak admin console is at `http://localhost:8081`. Its local admin credentials are in `.env`. The local demo uses plain HTTP and example credentials. Do not expose these services to the internet or reuse the example passwords elsewhere.

To stop the app, run `docker compose down`. This stops the containers and keeps the PostgreSQL volume. Keycloak's local demo realm is imported when its container starts; manual Keycloak console changes can be lost when that container is recreated.
