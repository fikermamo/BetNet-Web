# BetNet — Property Transaction & Handover Workflow

## 1. End-to-End Lifecycle
1. **Discovery & Verification Review**: Buyer browses published listings (`ListingStatus.PUBLISHED`) and reviews property details and verification status.
2. **Buyer Digital Commission Agreement**: Before sending a first inquiry, the buyer must accept the current `BUYER` commission agreement (`AgreementService.requireCurrentAcceptance`). Declining cancels the contact action cleanly.
3. **Inquiry, Messaging & Viewing**: Buyer sends inquiry and optional viewing appointment (`InquiryService`, `AppointmentService`).
4. **Seller Digital Commission Agreement**: Before publishing a property (`ListingStatus.PUBLISHED`), the seller must accept the current `SELLER` commission agreement (`PropertyService`).
5. **Purchase Request & Negotiation**: Buyer submits a `PurchaseRequest`; seller accepts to initiate `SaleTransaction`. Either party can propose or confirm the final agreed sale price (`POST /api/v1/transactions/{id}/price-proposals`).
6. **Written Sale Agreement**: Authorized parties upload private written sale agreement documents (`POST /api/v1/transactions/{id}/documents`), stored privately via `FileStorageService`.
7. **Separate Commission Payments**: Buyer and seller each submit their separate 2% commission payment evidence (`POST /api/v1/transactions/{id}/commission-payments`). Administrators manually verify or reject submissions (`POST /api/v1/admin/commission-payments/{paymentId}/verify` or `/reject`).
8. **Handover & Completion**: Both buyer and seller confirm actual handover (`POST /api/v1/transactions/{id}/handover-confirmations`). If no unresolved disputes exist (`TransactionDispute`), an administrator finalizes the sale (`POST /api/v1/admin/transactions/{id}/complete`), setting the transaction `COMPLETED` and the property `ListingStatus.SOLD`.
