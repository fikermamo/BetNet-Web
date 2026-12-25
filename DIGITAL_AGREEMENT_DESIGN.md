# BetNet — Versioned Digital Commission Agreement Design

## 1. Data Model
- `agreements` (`CommissionAgreement`): `id`, `agreementType` (`BUYER`, `SELLER`, `GENERAL`, `PRIVACY`), `version`, `title`, `summary`, `content`, `commissionRate`, `status` (`DRAFT`, `PUBLISHED`, `ARCHIVED`), `effectiveDate`, `createdByAdminId`, `createdAt`, `publishedAt`.
- `agreementAcceptances` (`AgreementAcceptance`): Immutable acceptance evidence containing `id`, `userId`, `userRole`, `agreementId`, `agreementType`, `agreementVersion`, `contentSnapshot`, `commissionRate`, `propertyId`, `transactionId`, `status`, `acceptedAt`.

## 2. Immutability & Versioning Rules
- Published agreements cannot be edited (`AgreementService.updateDraftVersion` rejects non-draft versions).
- Publishing a new version archives prior published versions and requires fresh acceptance before governed actions (`InquiryService.createInquiry`, `PropertyService.changeListingStatusBySeller(..., PUBLISHED)`).
- Users cannot modify or delete their acceptance records.

## 3. Ethiopian Legal Review Notice
All default agreement texts are clearly labeled as **drafts requiring review by a qualified Ethiopian legal professional** (referencing Ethiopian Civil Code Articles 2877–2879, Commercial Code brokerage provisions, and Criminal Code anti-forgery provisions). Electronic checkbox acceptance does not replace legally required written immovable-property sale contracts or Land Administration registration.
