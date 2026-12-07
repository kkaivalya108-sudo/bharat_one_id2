# Real personal-data readiness checklist

**Status: not ready for real people or real identity information.** This document is a product and engineering checklist for the student project. It is not legal advice, a compliance certification, or permission to collect Aadhaar, PAN, biometrics, caste, religion, documents, or other real personal data.

## What the profile can contain today

The local profile now supports a user-entered display name, date of birth, a contact sample fragment (maximum four digits), district, state/territory, language, optional caste/religion categories, short Aadhaar/PAN sample suffixes (maximum four characters), and two programme examples. The interface and database block full contact, Aadhaar, and PAN numbers. These fields are still sensitive if real values are entered: use invented values only. Authentication is handled by the local Keycloak service; Bharat OneID keeps an internal account UUID and the issuer/subject reference needed to map the signed-in account. Practice applications do not copy these profile fields; the staff view does not show profile details. Hardware pairing is a local demo check only: RC522 UIDs are copyable and USB serial messages can be imitated, so it cannot establish real identity.

The app currently offers a minimized data export and correction of its small demo profile. It does **not** provide account/profile deletion, a complete rights request or grievance process, approved retention periods, backup deletion, production encryption/key management, or a security incident response operation. Its Docker Compose deployment is for one developer's computer. The engineering features that exist do not make it legally or operationally safe for real personal data.

## India legal review to commission

The Digital Personal Data Protection Act, 2023 and the Digital Personal Data Protection Rules, 2025 have phased commencement. The Gazette notifications dated 13 November 2025 set multiple effective dates; as of 6 December 2026, some provisions/rules have commenced while several core provisions are scheduled for 13 May 2027. Counsel must check the latest Gazette notifications, corrigenda, rules, exemptions, and commencement dates again before any launch. Do not use the phased schedule as a reason to collect data early.

For Aadhaar, the Act and current UIDAI regulations must be reviewed for the exact proposed activity. Consent, purpose limits, notice, permitted verification modes, entity status/authorization, data security, and restrictions on biometric/Aadhaar information may apply differently depending on whether the service is an authentication requesting entity, an offline verification-seeking entity, or neither. This student project has no UIDAI authorization or provider agreement and must not attempt Aadhaar authentication or create an Aadhaar database.

PAN use and any tax-system integration also require a separate current-law review and an authorized source/provider. Do not add a PAN form field as a shortcut. Caste, religion, date of birth, phone number, address, documents, and fingerprints must each have a specific justified purpose, field-level access rules, and a lifecycle plan before they are considered.

## Product and legal decisions required

- Identify the real organization responsible for the service and whether it acts as a Data Fiduciary, Data Processor, or another role for each flow.
- For every proposed field, record the exact purpose, applicable lawful ground, data source, recipients, who can view it, whether it is mandatory, and a usable alternative when it is optional.
- Determine whether children may use the product and establish any required age checks, parent/guardian processes, and safeguards before collecting their information.
- Confirm which government/provider integrations are legally available, who is authorized to call them, and the permitted fields and retention. An NFC/RFID tap alone does not prove identity, consent, or authority to retrieve records.
- Define retention, correction, deletion, account closure, backups, immutable audit history, legal holds, grievance handling, and incident/breach reporting with counsel. The existing append-only audit design needs a reviewed way to retain only necessary evidence without keeping unnecessary personal identifiers forever.
- Assign a real privacy/grievance contact and decide whether any additional obligations apply to the organization, including Significant Data Fiduciary requirements if relevant.

## Engineering gates before any pilot

1. **Data map and minimization:** maintain a field register with purpose, classification, source, recipients, retention, and delete behavior. Do not collect a field just because a scheme might use it later.
2. **User notice and choice:** prepare a reviewed, plain-language notice that names the organization, lists each purpose and data item, explains sharing/retention/choices, supports required languages and accessibility, and is versioned. Record the relevant notice and purpose when the person makes a choice. A general “I agree” checkbox is not a substitute for a valid flow.
3. **Rights and support:** implement authenticated access, correction, erasure/withdrawal where applicable, grievance submission and response tracking, and escalation. Explain exceptions and legitimate records that cannot simply be deleted.
4. **Security architecture:** separate identity claims from profile/application data; use encryption in transit and at rest with managed keys and rotation; use field-level encryption for particularly sensitive identifiers if they are legally allowed at all; enforce least privilege and purpose-based staff roles; add MFA for privileged users, rate limiting, session controls, secure recovery, redacted logs, and auditable access.
5. **Operations:** establish approved hosting/data-location decisions, processor contracts, secrets management, backups and tested restore/deletion, vulnerability/dependency handling, monitoring, incident response, and a breach communications process.
6. **Verification and release:** complete privacy/security threat assessments, independent penetration/security review, authorization checks, deletion/retention tests, and a written legal sign-off before a limited pilot. Keep production data out of local development, fixtures, screenshots, logs, and test accounts.

## Profile design direction (not active fields)

The product may later show separate, purpose-labeled sections such as contact preferences, basic profile details, verified claims, source and verification status, expiry/correction status, and consented sharing. These are design areas, not permission to collect them now. A verified claim must identify its source and freshness; a self-entered answer must never be presented as verified. Aadhaar, PAN, caste, religion, documents, and biometrics are not proposed as general-purpose profile fields.

## Official primary sources

- [Digital Personal Data Protection Act, 2023 — India Code](https://www.indiacode.nic.in/bitstream/123456789/22037/1/a2023-22.pdf)
- [Digital Personal Data Protection Rules, 2025 and commencement information — MeitY](https://www.meity.gov.in/documents/act-and-policies/digital-personal-data-protection-rules-2025-gDOxUjMtQWa)
- [Gazette: phased commencement notification for the DPDP Act — MeitY](https://www.meity.gov.in/static/uploads/2025/11/c56ceae6c383460ca69577428d36828b.pdf)
- [Aadhaar Act, 2016 — UIDAI](https://uidai.gov.in/en/aadhaar-act)
- [Current UIDAI regulations index](https://www.uidai.gov.in/od/about-uidai/legal-framework/updated-regulation.html)
- [UIDAI paperless offline e-KYC information](https://uidai.gov.in/en/aadhaar-paperless-offline-e-kyc)

Check the latest official version of every applicable law/regulation and get qualified legal advice for the actual operating organization and exact data flow.
