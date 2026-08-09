# Pricing and Discount Review

Status: Accepted on 2026-08-06

## 1. Why pricing is designed before the database

Price is not one number. A customer total may contain supplier cost, markup, promotion, booking fee, included tax, and charges payable at the hotel. If we store only `total_price`, we cannot explain a price, issue a reliable refund, investigate a complaint, or calculate revenue.

Every search result and booking price snapshot should preserve a breakdown.

## 2. Proposed vocabulary

| Term | Meaning |
|---|---|
| Supplier total | Supplier-provided total for the complete stay and all requested rooms, including supplier-included tax where applicable |
| Markup | Percentage-based commercial amount added by our platform |
| Selling subtotal | Supplier total plus markup |
| Promotion discount | One eligible coupon, last-minute deal, or weekly deal reduction |
| Discounted subtotal | Selling subtotal minus promotion discount |
| Booking fee | Fixed platform charge added after the promotion |
| Payable now | Amount processed by our payment provider |
| Local charges | Charges displayed to the traveller but payable directly at the property |

## 3. Proposed calculation order

For MVP:

```text
supplierTotal     = sum of supplier totals for all requested rooms
markupAmount      = round(supplierTotal * markupPercent)
sellingSubtotal   = supplierTotal + markupAmount
discountAmount    = round(sellingSubtotal * selectedDiscountPercent)
discountedSubtotal = sellingSubtotal - discountAmount
payableNow        = discountedSubtotal + bookingFee
```

Local charges are not included in `payableNow`. They are displayed separately.

## 4. Worked example

Search:

- London
- Three nights
- Two rooms
- Room 1 supplier total: GBP 240.00
- Room 2 supplier total: GBP 160.00

Commercial rules:

- Markup: 15%
- Eligible coupon: 10%
- Booking fee: GBP 10.00
- Local hotel charge: GBP 20.00

Calculation:

| Component | Calculation | Amount |
|---|---:|---:|
| Supplier total | 240.00 + 160.00 | GBP 400.00 |
| Markup | 400.00 x 15% | GBP 60.00 |
| Selling subtotal | 400.00 + 60.00 | GBP 460.00 |
| Coupon discount | 460.00 x 10% | GBP 46.00 |
| Discounted subtotal | 460.00 - 46.00 | GBP 414.00 |
| Booking fee | Fixed | GBP 10.00 |
| **Payable now** | 414.00 + 10.00 | **GBP 424.00** |
| Payable at property | Display only | GBP 20.00 |

Platform gross commercial amount before operating/payment costs is GBP 24.00: markup GBP 60.00 plus fee GBP 10.00 minus funded discount GBP 46.00. This is not automatically accounting profit.

## 5. Money rules

- Use Java `BigDecimal`, never `double` or `float`, for money.
- Store and transmit an ISO 4217 currency code with every monetary value.
- MVP supports GBP only; reject rather than silently convert another currency.
- Normalize percentages before use and reject negative or 100%+ values.
- Round calculated monetary components to two decimal places using `HALF_UP` for this portfolio decision.
- Do not round intermediate percentage rates.
- Require every value in a price calculation to have the same currency.
- Store the rule IDs and versions used to create a booking price.

The rounding policy is a product/accounting decision. `HALF_UP` is our explicit default, not a universal rule.

## 6. Promotion eligibility and priority

Only one promotion can apply.

Priority:

1. A supplied, valid coupon
2. An eligible last-minute deal
3. An eligible weekly deal
4. No promotion

Coupon rules:

- Coupon code comparison is normalized, but the stored original code remains auditable.
- Minimum nights equals `checkOutDate - checkInDate`.
- Minimum spend is evaluated against the selling subtotal, before discount and booking fee.
- Allowed weekday is evaluated when the coupon is redeemed, in the `Europe/London` business timezone.
- The coupon must remain active when the booking price is revalidated.
- An invalid supplied coupon produces an explicit validation result; it is not silently ignored.

Weekly deals:

- Select ten eligible properties per destination and ISO week.
- Selection is deterministic from destination, week, promotion version, and property ID.
- The same eligible catalogue produces the same selection throughout that week.
- A changed/deactivated rule increments its version and invalidates its selection cache.

Last-minute deals:

- Eligible when check-in is from today through seven calendar days ahead in `Europe/London`.
- The property and destination must match the active deal configuration.
- The promotion must be valid for the requested check-in date.
- Last-minute results are promoted in ordering but still obey requested filters.

## 7. Cache rule

Cache normalized supplier availability, not the final customer price.

Why: a markup, fee, or promotion can change while supplier availability is still cached. If we cache only the final total, customers may see expired commercial rules.

The supplier-availability cache key must include every supplier-result-affecting input:

- supplier identity and contract/account context;
- destination identifiers;
- check-in and check-out dates;
- each room's adult count and sorted child ages;
- requested currency, culture, market, and relevant supplier flags;
- explicitly requested property IDs, if any.

Pricing and promotions are applied after cache retrieval using the current active rule versions. Coupon results are not stored in the shared availability cache.

## 8. Quote and price-change policy

Search/detail responses return a short-lived `quoteId`, `expiresAt`, price breakdown, rule versions, and cancellation summary.

At booking time:

1. Load the quoted context.
2. Refresh supplier details and terms.
3. Recalculate with currently valid commercial rules.
4. Compare the refreshed payable amount with the amount the traveller accepted.

Outcomes:

- Same price: continue.
- Lower price: continue using the lower amount and show/store the saving.
- Higher price: stop with a `PRICE_CHANGED` response containing a new quote; require explicit customer acceptance.
- Currency changed or rate unavailable: stop and require a new search.

Never capture more than the traveller explicitly accepted.

## 9. Required tests

- Multi-room totals
- Zero and boundary percentage cases
- Half-cent rounding boundaries
- Currency mismatch rejection
- Coupon minimum-night and minimum-spend boundaries
- Weekday behavior around midnight and daylight-saving changes
- Promotion priority and non-stacking
- Deterministic weekly selection
- Last-minute date boundaries
- Deactivated/changed promotion invalidation
- Same, decreased, increased, unavailable, and currency-changed booking revalidation
- Concurrent configuration updates during quote creation

## 10. Review decision

Accepting this document locks the MVP's pricing semantics. Later changes remain possible, but they would require versioned rules, database migrations where necessary, and regression tests.
