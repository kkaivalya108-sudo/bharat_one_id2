# Beginner guide: download a copy of your demo data

## Where to find it

Sign in to the local demo and open the home page. In the **Your data** section, choose **Download my data**. Your browser downloads a file named `bharat-oneid-my-data.json`.

The same export is also available to an authenticated API client at `GET /api/v1/me/export`. The API uses the same Keycloak bearer token and scope as the other protected `/api/v1` routes.

## What the file contains

- The internal account reference and when its local record was created
- Your OneID profile fields and when the profile was last updated, including any saved short sample fragments
- Your fictional practice applications, including their current demo status and the version of the fictional rules used
- Friendly descriptions and times for your safe account activity
- A format version and a note describing the learning-demo limits

The app looks up the account from your signed-in session or access token. You cannot supply another account ID to download someone else's records.

## What the file leaves out

The export does not contain login passwords, access tokens, email addresses, or uploaded image bytes. It includes profile fields (including annual household income), labels and upload dates for sample images, optional profile categories, and practice application records. Uploaded images remain available on the profile edit page to their owner.

The export response includes a **no-store** cache instruction. This asks browsers and other HTTP caches not to save the response as a reusable cached copy. The downloaded file itself is saved by your browser, so treat it as private and delete it when you no longer need it.

Each download is added to your account activity as “You downloaded a copy of your demo data.” This feature is for learning and is not a legal-compliance guarantee or production export service.

## New terms

- **JSON** is a plain-text format for structured data. It can be opened in a text editor and is commonly used to exchange data between programs.
- **API** is a program-to-program way to request information or perform an action.
- **Bearer token** is a temporary credential an API client sends to prove it has signed in. Do not share it or put it in an exported file.
- **no-store** is an HTTP instruction asking the browser and caches not to keep a reusable cached response.
