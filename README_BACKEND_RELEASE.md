# ShopEase Backend Release (Orange Money Deferred)

This release is based on the uploaded ShopEase Spring Boot project. It preserves the existing authentication, user, product, seller, seller-subscription, Cloudinary, MTN MoMo seller-subscription payment, webhook, reconciliation and outbox code. It adds the Cart, Inventory, Orders, Checkout, customer MTN MoMo payment, COD, seller fulfilment/dashboard, Delivery, Returns/Refund records, Product Reviews, Notifications and Admin Dashboard modules.

## Technology

- Java 21
- Spring Boot 4.1.4-SNAPSHOT (same parent version as the supplied project)
- Spring MVC, Spring Security Resource Server, Spring Data JPA / Hibernate
- PostgreSQL
- Flyway migrations
- Cloudinary product image storage
- MTN MoMo Collection
- XAF / FCFA money amounts
- No Lombok

## Included functionality

| Module | Included functionality |
|---|---|
| Authentication | Registration, email verification, login, JWT access/refresh tokens, logout and password reset (existing code) |
| Users | User profile and role management (existing code) |
| Products | Categories, ShopEase products, seller products, public product search and admin seller-product review (existing code) |
| Sellers | Seller application, admin approval and subscription plans/renewals (existing code) |
| Product images | Cloudinary uploads, image ordering/primary image and cleanup jobs (existing code) |
| Cart | Customer cart, add/update/remove/clear and server-side product-price lookup |
| Inventory | Stock on hand, reserved stock, available stock, low-stock threshold, transactional reservation and stock commit/release |
| Orders | Order snapshots, unique order number, order items, address snapshot and status history |
| Checkout | Server-side price calculation, stock reservation and server-configured shipping fee |
| Payments | Cash on Delivery and customer MTN MoMo request-to-pay/status verification; existing seller subscription MTN payment flow retained |
| Seller dashboard | Product/order counts, delivered sales totals and order fulfilment states |
| Delivery | Admin-created delivery records, carrier/tracking code and status tracking |
| Returns/refunds | Customer return requests, admin approval/rejection and a manually recorded refund workflow |
| Reviews | Purchase-verified product reviews, moderation and public approved reviews |
| Notifications | Per-user in-app notifications and optional post-commit email notifications |
| Admin dashboard | User, seller, product, order, return, review and successful order-payment summary metrics |

## Orange Money

Orange Money is intentionally not enabled in this release. Its gateway and configuration classes have been removed. The existing database migration checks retain the historical `ORANGE_MONEY` value for compatibility with the supplied schema history, but the application exposes MTN MoMo only. Orange Money can be added after frontend integration as requested.

## Important payment behaviour

- Customer order payments use a separate `order_payments` table. They do not reuse the existing `payment_transactions` table, because that table is specifically tied to seller subscriptions.
- Customer MTN order payments use the existing MTN client and token service. The customer app polls `GET /api/v1/orders/{orderId}/payment`; the backend verifies MTN's reference, amount, XAF currency and payer number before confirming an order.
- The existing MTN webhook/outbox pipeline remains for seller-subscription payments. It has not been changed to process customer order callbacks.
- Refunds are recorded as manual refunds. An admin must execute the actual refund through the relevant merchant/payment channel and then record the completion reference. This release does not claim to automatically send refunds to an MTN wallet.
- Cash on Delivery is confirmed at checkout. Stock is committed at that point.

## Inventory behaviour

- Migration V20 creates one inventory record for every existing product and installs a database trigger to create an inventory row whenever a product is inserted later.
- New inventory rows start at zero stock. Admins or sellers must set real stock quantities before a product can be purchased.
- A checkout reserves stock while a customer completes MTN payment. On confirmed payment, reserved quantity is deducted from stock on hand. Failed or cancelled unpaid orders release reservations.
- `InventoryReservationExpiryService` releases checkout reservations after the reservation window only when an MTN payment has not been initiated. It deliberately does not release stock while an MTN request is outstanding, because a delayed provider success could otherwise create an oversell/paid-but-cancelled order.

## Configuration

Set the following as Windows User Environment Variables. Do not place secrets in `application.properties`, source code or ZIP files.

Required for normal startup:

- `DB_URL` (for example `jdbc:postgresql://localhost:5432/shopease_db`)
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET` (Base64-encoded random secret; use at least 64 random bytes)
- `CLOUDINARY_CLOUD_NAME`
- `CLOUDINARY_API_KEY`
- `CLOUDINARY_API_SECRET`

Required when initiating MTN payments:

- `MTN_MOMO_BASE_URL` (sandbox default is supplied)
- `MTN_MOMO_ENVIRONMENT` (for example `sandbox`)
- `MTN_MOMO_SUBSCRIPTION_KEY`
- `MTN_MOMO_API_USER`
- `MTN_MOMO_API_KEY`
- `MTN_MOMO_CALLBACK_URL` is still used by the existing seller-subscription flow; customer order payments in this release are confirmed by authenticated server-side status polling.

Optional:

- `CHECKOUT_SHIPPING_FEE_XAF` (server-side fixed shipping fee; defaults to `0`)
- `NOTIFICATION_EMAIL_ENABLED` (`true` only after SMTP is configured; defaults to `false`)
- `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`
- `INVENTORY_RESERVATION_CLEANUP_INTERVAL_MS` (defaults to 60000)

`spring.datasource.password` has no hard-coded fallback in this release. Set `DB_PASSWORD` before starting the application.

## Database migrations

Flyway owns the schema. Do not edit previously applied migrations. This release includes:

- V19 customer carts (retained exactly from the previously delivered Cart ZIP)
- V20 inventory
- V21 customer orders, order items, history and seller fulfilments
- V22 inventory reservations
- V23 customer order payments
- V24 deliveries
- V25 returns and refunds
- V26 product reviews
- V27 in-app notifications

The existing V1-V18 migrations are retained.

## Build and run on Windows / VS Code

Open the extracted `backend` folder in VS Code and open Terminal → New Terminal.

```powershell
.\mvnw.cmd "-Dmaven.test.skip=true" clean package
```

Then:

```powershell
.\mvnw.cmd "-Dmaven.test.skip=true" spring-boot:run
```

The test-skip option is only for the first application package/startup check. After configuring PostgreSQL, Cloudinary, JWT and mail settings, run the automated tests separately and add integration tests for the new checkout/payment workflows before production.

## API endpoints added

The endpoint list and example payloads are in `API_ENDPOINTS.md`.

## Release verification note

The source package has been assembled and statically inspected. A Maven compile could not be completed in the packaging environment because the Maven wrapper could not download Maven 3.10.1 from Maven Central. Therefore this ZIP is **not represented as a Maven-build-verified or production-certified release**. Run the build command above in your configured Windows development environment before replacing your working project. The previous project should be kept as a backup until the build and migration run successfully.
