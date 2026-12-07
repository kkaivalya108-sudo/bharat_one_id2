# OneID profile: beginner guide

Open [http://localhost:8080/profile](http://localhost:8080/profile) after signing in. This is the read-only OneID overview. Choose **Edit profile** to open `/profile/edit`, where you can change demo details and upload sample images.

## Profile details

- **Display name**: the name shown on the local OneID card.
- **Date of birth**: optional example data used for age-based program criteria.
- **Contact sample fragment**: optional, limited to four digits.
- **State, district, and language**: optional profile examples.
- **Caste category**: optional demo category which may be used by a program only when its administrator adds that criterion.
- **Religion**: optional profile example; it is not used by current program criteria.
- **Annual household income**: optional rupee amount used for criteria when a program has an income limit. This value is self-entered and not independently verified.
- **Programme answers**: sample yes/no answers kept for compatibility with the program practice flow.

## Generated document images

The edit page accepts PNG or JPEG images up to 5 MB each, with a maximum of ten images per account. Choose a label such as identity card, tax card, caste certificate, or income certificate. You can upload, view, or delete images. The database stores the image, and the server checks ownership before showing it. Use fictional details and AI-generated images only. The image and its text are not verified against an authority.

## Card and scanner status

The card is a local account reference, not a government ID. The signed-in web account protects profile and document access. As an extra local demo check, the app compares a tapped card's digest or a fingerprint sensor's matched slot with the credentials linked to that account before allowing profile edits. These checks are imitable and do not establish a real person's identity; they are not production security.

## Beginner terms

- **Profile**: details associated with your signed-in account in this local project.
- **Certificate category**: a label describing the kind of sample image you uploaded; it does not prove that the image is authentic.
- **Eligibility criterion**: a condition a program administrator configures, such as minimum age, income limit, category, or required document label.
- **Verified**: checked by an authorized source. Data and documents in this learning demo are not verified.
- **OneID reference**: a local project number used to connect your sign-in to this demo's profile and applications.

The project is an educational MVP and is not ready for real personal information. See the [privacy page](http://localhost:8080/privacy) and [real-data readiness checklist](real-data-readiness.md).
