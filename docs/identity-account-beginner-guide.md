# The private Bharat OneID account record: beginner guide

## What this step adds

After a successful Keycloak sign-in, Bharat OneID now creates or finds one small account row in PostgreSQL. This connects an external sign-in account to a random internal Bharat OneID account ID.

It stores only:

- **Internal ID:** a random UUID created by Bharat OneID.
- **Issuer:** the address of the trusted Keycloak realm.
- **Subject:** the account reference Keycloak assigned to this demo user.
- **Created time:** when the local account row was first made.

It does not store an email, password, Aadhaar number, document, or personal profile. Keycloak keeps and checks the demo password. The email `demo-citizen@example.test` is only a reserved placeholder for Keycloak's demo profile form.

## New terms

- **Person/account row:** one saved entry in a database table that represents a Bharat OneID account. In this step, it is only a link to a Keycloak account.
- **UUID:** a long, randomly generated ID. Bharat OneID uses it internally so pages do not need to use Keycloak's account reference as the application's own ID.
- **Issuer:** the trusted sign-in service that created an account reference.
- **Subject:** the account's unique reference inside that issuer. Issuer plus subject together identifies the same account reliably.
- **Migration:** a numbered SQL change that Flyway applies once. V2 adds the new `persons` table without editing the earlier V1 migration.
- **Repository:** Java code that reads and writes a particular database table.
- **Service:** Java code that performs an application task. Here, the identity account service finds an existing mapping or creates it on first sign-in.
- **Login success handler:** code Spring runs after a valid Keycloak sign-in and before returning the browser to the home page.
- **Basic client scope:** a built-in Keycloak group of standard account claims. This project assigns it to both clients so their access tokens contain the `sub` claim (the user's stable Keycloak account reference).

## Files involved

- `src/main/resources/db/migration/V2__create_private_person_accounts.sql` creates the table and gives the app role only read/insert permission.
- `src/main/java/in/bharatoneid/identity/persistence/Person.java` describes one database row in Java.
- `PersonRepository.java` contains the database lookup used to find a row by issuer and subject.
- `IdentityAccountService.java` finds the account mapping or creates it if this is the user's first successful sign-in.
- `IdentityLoginSuccessHandler.java` runs that find-or-create action after Keycloak confirms sign-in.
- `HomeController.java` reads the account's internal ID and passes it to the page.
- `src/main/resources/templates/home.html` displays the internal account ID after sign-in.

## What you should see

After the code is rebuilt and you sign in, the page displays a **Bharat OneID account ID**. If you sign out and sign in again as the same demo user, the ID should stay the same. The database's unique rule on issuer plus subject prevents duplicate account rows for that user.

This is not yet identity proofing: the app has not verified a real-world person's identity. It only knows that Keycloak authenticated a local demo account.
