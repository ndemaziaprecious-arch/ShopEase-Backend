# ShopEase API additions

All endpoints use `/api/v1`. Unless marked public, endpoints require a valid JWT access token and the stated role. UUID values in the examples are placeholders.

## Cart — CUSTOMER

| Method | Path | Purpose |
|---|---|---|
| GET | `/cart` | Get the current customer's cart |
| POST | `/cart/items` | Add product `{ "productId": "UUID", "quantity": 2 }` |
| PATCH | `/cart/items/{cartItemId}` | Update quantity `{ "quantity": 3 }` |
| DELETE | `/cart/items/{cartItemId}` | Remove an item |
| DELETE | `/cart` | Clear the cart |

## Inventory — SELLER / ADMIN

| Method | Path | Role | Purpose |
|---|---|---|---|
| GET | `/seller/inventory` | SELLER | List inventory for seller-owned products |
| GET | `/seller/inventory/{productId}` | SELLER | Read one product's inventory |
| PUT | `/seller/inventory/{productId}` | SELLER | Set stock `{ "stockOnHand": 35, "lowStockThreshold": 5 }` |
| GET | `/admin/inventory/low-stock` | ADMIN/SUPER_ADMIN | List low-stock products |
| GET | `/admin/inventory/{productId}` | ADMIN/SUPER_ADMIN | Read inventory |
| PUT | `/admin/inventory/{productId}` | ADMIN/SUPER_ADMIN | Set stock and low-stock threshold |

Stock cannot be set below reserved quantity. Seller inventory routes require an approved seller with an active subscription and product ownership.

## Customer orders and checkout — CUSTOMER

| Method | Path | Purpose |
|---|---|---|
| POST | `/orders/checkout` | Create an order from the current cart and reserve stock |
| GET | `/orders` | List own orders |
| GET | `/orders/{orderId}` | Get own order |
| GET | `/orders/{orderId}/history` | Get status history |
| POST | `/orders/{orderId}/cancel` | Cancel an eligible unpaid order or Cash-on-Delivery order |
| GET | `/orders/{orderId}/delivery` | Track delivery |
| POST | `/orders/{orderId}/payment` | Start MTN payment; requires `Idempotency-Key` header |
| GET | `/orders/{orderId}/payment` | Query MTN payment status from the provider |
| POST | `/orders/{orderId}/returns` | Request a return after delivery |
| GET | `/returns` | List own returns |

Checkout request example:

```json
{
  "recipientName": "Customer Name",
  "recipientPhone": "+2376XXXXXXXX",
  "addressLine1": "Street and house details",
  "addressLine2": "Optional landmark",
  "city": "Buea",
  "region": "South-West",
  "country": "Cameroon",
  "deliveryNote": "Call on arrival",
  "paymentMethod": "MTN_MOMO"
}
```

Set `paymentMethod` to `CASH_ON_DELIVERY` for COD. Do not send a client-calculated product total or shipping fee; the backend recalculates product prices and applies `CHECKOUT_SHIPPING_FEE_XAF` from server configuration.

MTN order-payment request example:

```json
{ "phoneNumber": "+2376XXXXXXXX" }
```

## Seller orders and dashboard — SELLER

| Method | Path | Purpose |
|---|---|---|
| GET | `/seller/dashboard/summary` | Product/order/sales summary |
| GET | `/seller/orders` | Orders containing the seller's products; item list is filtered to that seller |
| PATCH | `/seller/orders/{orderId}/fulfillment` | Change own fulfilment to `PROCESSING` or `READY_FOR_PICKUP` |

Fulfilment request example:

```json
{ "status": "PROCESSING" }
```

Sellers can continue to fulfil orders for already-placed purchases if their subscription later expires, provided the seller account remains approved.

## Admin orders and dashboard — ADMIN / SUPER_ADMIN

| Method | Path | Purpose |
|---|---|---|
| GET | `/admin/dashboard/summary` | Platform summary metrics |
| GET | `/admin/orders` | List orders |
| PATCH | `/admin/orders/{orderId}/status` | Update an allowed order status |
| POST | `/admin/deliveries/{orderId}` | Create delivery `{carrier}` and optional `note` request parameters |
| GET | `/admin/deliveries/{orderId}` | Read delivery |
| PATCH | `/admin/deliveries/{orderId}` | Update carrier/tracking/status |
| GET | `/admin/returns` | List return requests |
| PATCH | `/admin/returns/{id}/review` | Approve/reject return `{ "approved": true, "adminNote": "..." }` |
| PATCH | `/admin/returns/{id}/complete-refund` | Record completed manual refund `{ "reference": "receipt/reference" }` |
| GET | `/admin/reviews/pending` | List pending reviews |
| PATCH | `/admin/reviews/{id}` | Moderate review `{ "status": "APPROVED", "adminNote": "..." }` |

Admin order status request example:

```json
{ "status": "PROCESSING", "note": "Seller confirmed fulfilment." }
```

Delivery update example:

```json
{
  "carrier": "Local delivery partner",
  "trackingCode": "SHP-TRACK-001",
  "status": "IN_TRANSIT",
  "deliveryNote": "Package dispatched"
}
```

Delivery status values: `PREPARING`, `IN_TRANSIT`, `OUT_FOR_DELIVERY`, `DELIVERED`, `FAILED`.

## Reviews — CUSTOMER / PUBLIC

| Method | Path | Role | Purpose |
|---|---|---|---|
| GET | `/products/{productId}/reviews` | Public | List approved reviews |
| POST | `/products/{productId}/reviews?orderId={orderId}` | CUSTOMER | Create a purchase-verified review |

Review request example:

```json
{ "rating": 5, "title": "Great product", "comment": "Works as described." }
```

A customer can review a product only if it is present in a delivered order, and can submit only one review per product.

## Notifications — AUTHENTICATED USER

| Method | Path | Purpose |
|---|---|---|
| GET | `/notifications` | List current user's latest notifications |
| GET | `/notifications/unread-count` | Count unread notifications |
| PATCH | `/notifications/{id}/read` | Mark one notification read |
| PATCH | `/notifications/read-all` | Mark latest notifications read |

## Existing endpoints retained

Existing `/auth`, `/products`, `/admin/products`, `/seller/products`, `/seller-subscriptions`, `/payments` (seller subscription payments), and `/webhooks/mtn` endpoints are retained from the supplied project.
