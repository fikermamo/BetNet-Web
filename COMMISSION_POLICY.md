# BetNet — Dual Commission Policy (2% Buyer + 2% Seller)

## 1. Commission Structure
- **Buyer Commission**: **2%** (`0.02`) of the **final agreed sale price**.
- **Seller Commission**: **2%** (`0.02`) of the **final agreed sale price**.
- **Total BetNet Commission**: **4%** of the final agreed sale price.
- **Example (`5,000,000 ETB` final agreed price)**:
  - Buyer Commission = `100,000.00 ETB`
  - Seller Commission = `100,000.00 ETB`
  - Total BetNet Commission = `200,000.00 ETB`

## 2. Calculation & Rate Rules
- All authoritative monetary calculations use server-side `java.math.BigDecimal` with `RoundingMode.HALF_UP` (scale 2).
- Asking price is never treated automatically as the final agreed sale price.
- Commission rates are configurable by an administrator (`PUT /api/v1/admin/commission-rate`), while existing accepted agreements and transactions preserve the rates in effect at acceptance.
- Seller subscription fees and BetNet sale commissions are tracked in separate entities and workflows.
- Property purchase payments between buyer and seller are tracked separately from BetNet commission payments.
