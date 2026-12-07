# Bharat OneID: product vision and next phase

This document expands the project vision into buildable stages. The current release remains a local learning demo. Real Aadhaar, PAN, voter, and benefit-service integrations are not configured or authorized in this repository.

## Product goal

The name Bharat OneID means a supplementary identity and service account that helps a person keep verified information current across participating services. It should reduce repeated updates and document handling, while each government authority remains the source of truth for the identity it issues.

The product has three main parts: **government-program applications**, the **Bharat OneID profile and consented data sharing**, and **physical/assisted registration**. The demo must clearly distinguish sample data from real government records.

## Proposed user journey

1. **Start with a demo account.** The first screen should let a beginner explore a fictional account and end-to-end sample program journey. Creating a personal OneID profile comes later, after the data and security policy is ready.
2. **Create the OneID profile.** The person sees each field, source, verification state, last-checked date, purpose, and sharing permission. A correction in OneID is not shown as updated at Aadhaar, PAN, or another authority until that authority confirms it.
3. **Find services and prepare applications.** Explain every eligibility requirement as met, not met, or unknown. Prepare a draft from the minimum necessary attributes. The person reviews and approves it before submission unless a particular authorized program later supports a separately consented, revocable automatic-submission mandate.
4. **Track each application.** Display whether a status came from the local demo or an official provider, with its timestamp and source.
5. **Book an assisted OneID registration appointment through Telegram.** A person should be able to see available centers and times, reserve or cancel a slot, and receive a confirmation. Appointment booking must work before the person has an OneID profile. Start with fictional local slots; real centers require an authorized appointment source.
6. **Use a physical credential for consented access.** A card tap can authenticate the credential and request a limited data release. It must not dump all profile data to any reader. The person sees or pre-authorizes the exact recipient and fields, and the system records the release.

## Voting-age reminder

The first voting feature should be a **registration-readiness reminder**, not a promise that the person has been granted voting rights. Age 18 alone does not establish eligibility or add someone to an electoral roll. The Election Commission of India describes qualifications including Indian citizenship, attaining 18 on a qualifying date, ordinary residence in the relevant area, and not being disqualified. It lists four qualifying dates (1 January, 1 April, 1 July, and 1 October) and directs new general voters to submit Form 6. The Election Commission makes and updates the official roll; Bharat OneID cannot grant the right or mark a person registered.

For a future, explicitly opted-in feature, the app may use a verified date of birth to calculate the next qualifying date and send a reminder linking to the official voter portal. It must explain that citizenship, residence, disqualification, the live rules, and actual enrollment must be confirmed with official sources. Do not infer or store political preferences.

## Physical card and biometric design

Do not put Aadhaar/PAN numbers, profile fields, documents, or a reusable account number on a basic RFID tag. A static card ID can be copied and is not enough to authorize disclosure. The demo can use a simulated card first. A real prototype should use a cryptographic smart card/NFC credential that proves possession with a fresh challenge, then require user presence plus a PIN or an approved local biometric check.

The repository's [`hardware/` prototype](../hardware/README.md) includes a signup-first hardware demo at `/hardware-demo`. It records a card UID digest and fingerprint sensor slot in the current signup session, then links them to the OneID row at account creation. After sign-in, a matching card digest or sensor slot opens a short profile-edit window. This is local demo behavior only: the RC522 UID can be copied and USB serial messages can be imitated, so it is not real identity proof or production authentication.

The fingerprint reader should match locally inside a secure certified device/credential when the applicable system allows it. Do not build a fingerprint database or store raw fingerprint images/templates in Bharat OneID. A successful fingerprint match is only an authentication signal; it does not grant consent to send every profile field. A data reader must ask for a purpose-bound, minimal release and show which fields are shared.

## Telegram first release: registration appointments

Telegram is for **booking an appointment to register for Bharat OneID**, not application-status alerts. The local bot now lists fictional sample times and lets a person book, view, or cancel using a private chat. It works without an already-created OneID account or RFID card. It does not ask for Aadhaar, PAN, caste/religion details, documents, passwords, or OTPs. Real appointment centers and reminders need an authorized appointment source and are not connected yet.

The earlier local status-notification prototype is disabled. Appointment booking is also disabled by default while the rest of the application is built. To try it later, set the enable flag and configure a private Telegram bot token as described in [the beginner guide](telegram-updates-beginner-guide.md). No bot token is needed for the website demo.

## Profile data and update model

The eventual profile may hold name, phone, date of birth, address, and narrowly scoped verified claims. Aadhaar, PAN, caste, and religion should not be ordinary fields visible to every administrator. Store a sensitive attribute only if a defined feature truly requires it, a lawful and authorized source exists, the user sees the purpose, and encryption/retention/access controls are in place. Caste or religion should be shared only for a specific scheme that requires the field, never as a general profile export.

For updates across multiple authorities, show the source system, change request, submitted time, and each authority's separate result. Do not claim to update Aadhaar or PAN automatically unless that authority has an approved integration and confirms the change. Use a per-field consent and authorization flow; a card scan alone is not consent.

## Admin and staff access

Admin dashboards should default to aggregated counts and operational metadata: total registrations, appointment capacity/use, application counts by safe status, and service health. Do not grant every admin access to all profile data. Use separate roles for appointment staff, program operations, security/audit, and technical administration. Any necessary record-level access should be limited by purpose, logged, reviewed, and protected by stronger sign-in. Keep support staff from changing eligibility rules or reading sensitive identity claims by default.

## Build stages

### Stage A — identity foundations

- Explain the local account and trusted sign-in provider (now implemented at `/account`).
- Add a user-controlled, minimal profile only after choosing the exact fields and retention period.
- Add verified-claim metadata (source, verification time, expiry, and version) without treating self-reported data as verified.
- Add view, export, correction, revocation, and deletion/retention rules before collecting sensitive information.

### Stage B — Telegram registration appointments

- Offer a demo appointment center and time slots with capacity limits (implemented in V12).
- Allow a Telegram user without an existing OneID profile to see, book, and cancel a sample slot (implemented).
- Avoid collecting identity documents or government identifiers in chat.
- Add a staff view for appointment operations with role separation and aggregate metrics.

### Stage C — explainable service matching

- Add configurable, versioned rules with an explicit priority/specificity policy.
- Return met/not-met/unknown evidence and a plain-language reason for each rule.
- Add profile correction and re-evaluation. Preserve which rule version produced an earlier result.
- Prefill a reviewable draft from only the fields required by that program; show a preview and record the person's approval.
- Start with fictional profile facts and fictional programs; do not make real benefit decisions.

### Stage D — voter readiness reminder

- Use a verified birth date only after the user chooses this feature and sees its purpose.
- Calculate the next qualifying date using a versioned rule; prompt the user to confirm official requirements.
- Link to the official ECI voter portal and Form 6 guidance. Do not auto-register or claim the person is on the roll.
- Keep voter-reminder consent independent from appointment booking.

### Stage E — authorized real integrations

- Only after an official provider/API partnership and the required privacy/security review: document permitted data, purpose, consent, authentication, retention, correction, revocation, and incident handling.
- Use provider adapters with timeouts, circuit breakers, audit events, and a safe “unable to verify” result.
- Never scrape a government site or collect an Aadhaar/PAN number as a shortcut to an integration.

## Decisions and boundaries for the student demo

- The system can prepare recommendations and drafts; a person reviews them before submission.
- Telegram is an appointment channel, not an identity verifier or a place to send sensitive information.
- No Aadhaar/PAN number, identity document, biometrics, or real government application data is to be entered into the local demo.
- Real eligibility is not promised. Rules and provider results must be traceable to a named source and version.
- An RFID scan never grants blanket access to all profile data.
- Admin users see aggregate metrics by default; access to an individual's sensitive record needs a separate role and a recorded reason.
- The person may use the app without Telegram or a physical card.

## Official references checked 5 December 2026

- [Election Commission of India: How to register to vote](https://www.eci.gov.in/faq/en/how-to-register) — eligibility conditions, four qualifying dates, and Form 6.
- [Election Commission of India: Voters' Services Portal](https://voters.eci.gov.in/) — official voter services and registration entry point.
- [UIDAI: Aadhaar Act, 2016](https://uidai.gov.in/en/aadhaar-act) — Aadhaar authentication and consent provisions. Any real use must be reviewed against the current Act, regulations, and authorization requirements.
- [UIDAI: Paperless Offline e-KYC](https://uidai.gov.in/en/aadhaar-paperless-offline-e-kyc) — voluntary Aadhaar offline verification and consent information.
- [UIDAI: Aadhaar sharing regulations](https://upload.indiacode.nic.in/showfile?actid=AC_CEN_37_85_00001_201618_1517807328460&filename=soi_eng.pdf&type=regulation) — restrictions on sharing and use of identity information, including biometric restrictions.
- [MeitY: Digital Personal Data Protection Rules, 2025 and enforcement timeline](https://www.meity.gov.in/documents/act-and-policies/digital-personal-data-protection-rules-2025-gDOxUjMtQWa) — official rules and phased commencement information.

These links help shape a student project; they are not a legal review or permission to access government systems.
