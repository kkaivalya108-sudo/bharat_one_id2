# Your OneID account: beginner guide

The **Account** page at `/account` explains the local identity record used by this student project. It shows a random project reference, the sign-in provider, and when the local record was created. It also links to the account activity and data export pages.

## Creating an account and signing in

The user first opens **Set up card and fingerprint** at `/hardware-demo`. The page must receive an RFID tap first and then a successful fingerprint enrollment. The card UID is shown for checking and stored only as a one-way digest in the browser session; the fingerprint template remains inside the sensor and the app keeps its assigned slot. Then `/signup` reuses these staged values and asks for the fictional profile fields and password. On account creation, the database links that digest and fingerprint slot to the person record. The website generates a random `BOI-...` number and creates a local Keycloak account that uses that number as its username. Save the number. On `/login`, enter the OneID number; Keycloak then asks for the password. This project does not receive or store the password.

## What happens when you sign in

1. Keycloak, the local sign-in service, checks the demo username and password.
2. Keycloak gives the application a signed identity statement. The application checks who issued it and the account's unique subject value.
3. Bharat OneID uses that issuer-and-subject pair to find the same local `persons` row each time. The database gives that row a random UUID, which the site calls the local OneID reference.
4. The application uses the UUID to associate your own practice records and activity with your account.

The app does not store the Keycloak password or email address. The issuer is the identity service that made the sign-in statement. The subject is the unique account value inside that provider; the page intentionally does not display it. Local signup currently calls Keycloak's Admin API using the development administrator credentials configured in `.env`; this shortcut is for a single-computer learning demo and must be replaced by a restricted service account before a shared deployment.

## Beginner definitions

- **Identity provider**: a service that checks a person's sign-in and confirms an account to another application. Here, Keycloak is running locally for practice.
- **Issuer**: the identity provider's address. It tells the application which service made the identity statement.
- **Subject**: the provider's unique value for one account. It is not the password.
- **UUID**: a long, randomly generated reference used by software to distinguish one record from another.
- **Local account reference**: the UUID Bharat OneID uses inside this demo. It is not a national identity number and is not accepted by any real public service.

## Files involved

- `identity/web/IdentityAccountPageController.java` finds the signed-in person's existing account row and opens the account page.
- `templates/account.html` displays the safe account details and links to the person's activity and export.
- `identity/application/IdentityAccountService.java` matches the trusted sign-in issuer and subject to the app's internal person record.
- `identity/persistence/Person.java` represents that minimal database row.
- `db/migration/V2__create_private_person_accounts.sql` creates the row structure and its uniqueness rule.
- `identity/web/RegistrationPageController.java` manages the separate hardware demo session, verifies the two scan events, and requires both before signup.
- `identity/application/IdentityRegistrationService.java` creates the local account link, saves the profile, and pairs the RFID digest and sensor slot.
- `identity/application/KeycloakAccountProvisioner.java` creates the username/password account in the local Keycloak service.
- `db/migration/V21__add_local_signup_hardware_credentials.sql` creates the table for the hashed card UID and fingerprint slot. It does not store fingerprint data.

The page does not add a profile, collect a government identifier, or connect an external service. Telegram is being used as an optional demo booking channel for OneID registration appointments; the bot does not request identity information.
