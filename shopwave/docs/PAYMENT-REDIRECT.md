# Payment redirect: what was added and how to wire it

Razorpay sends the customer's browser back to `callback-url` + `?orderId=...` (it adds its own `razorpay_*` parameters).
The page reads the `orderId`, asks the payment service what really happened, and shows success, failure or pending.

```
Razorpay  ->  GET /api/payments/razorpay/callback?orderId=<id>&razorpay_payment_id=...&razorpay_payment_link_status=paid&razorpay_signature=...
                 |
          Angular PaymentResultComponent
                 |  GET /api/payments/orders/<id>      (payment service :8082, Bearer token attached)
                 v
          PaymentStatusResponse { paymentId, orderId, providerPaymentId, status, amountPaise, currency }
```

## Files (copy into your project, same paths)

| File | Change |
|---|---|
| `src/app/features/payment/payment-result.component.ts` | **new**: the page (all screens, polling, retry) |
| `src/app/core/payment.service.ts` | **new**: `GET /api/payments/orders/{orderId}` |
| `src/app/core/models.ts` | add `PaymentStatus`, `PaymentStatusResponse`, `PAYMENT_OUTCOME` (bottom of file) |
| `src/app/core/api.ts` | add `export const PAYMENT_API = environment.paymentApiBaseUrl;` |
| `src/environments/environment.ts` | add `paymentApiBaseUrl: ''` |
| `src/app/core/interceptors.ts` | also attach the token to `${PAYMENT_API}/api/payments` calls |
| `src/app/app.routes.ts` | routes `payment-result` and `api/payments/razorpay/callback` -> `PaymentResultComponent` (both behind `customerGuard`) |
| `proxy.conf.js` (replaces `proxy.conf.json`) + `angular.json` `proxyConfig` | dev only: serve the Angular app for Razorpay's redirect, send `/api/payments` to :8082 |

## What each status shows

| `PaymentStatus` | Screen |
|---|---|
| `PAID` | **Success**: amount, order id, payment reference, View my orders |
| `CREATING`, `PAYMENT_PENDING` | **Pending**: spinner, polls every 3 s for about 45 s, then "Still waiting" with Check again |
| `NEEDS_RECONCILIATION` | **Pending**: "We are verifying your payment, please do not pay again" (never shown as a failure) |
| `EXPIRED`, `CANCELLED`, `LINK_CREATION_FAILED` | **Failure**: specific message, Try payment again (calls `POST /api/orders/pay/{id}`), View my orders |
| HTTP 404 / 403 | "Could not find this payment" / "belongs to another account" |
| network or 5xx | retried 3 times, then an error page with Try again (never a false "failed") |
| no `orderId` | friendly empty state |

Rules the page follows:
- **The URL is not trusted.** `razorpay_payment_link_status=paid` is only used to word the pending message. Only the payment service's status decides, and a spoofed `...status=paid` on an expired payment still shows the failure page (tested).
- Razorpay's signature and payment ids are removed from the address bar (`/payment-result?orderId=...`); a refresh keeps working.
- If the session expired, the guard sends the customer to login and returns to this page with the full callback URL.

## Backend / config you need

1. **callback-url.** Two options, both work with this UI:
   - keep what you have (`.../api/payments/razorpay/callback`). In development the proxy rule in `proxy.conf.js` serves the Angular app for it.
     In production your web server must return `index.html` for that exact path (for nginx: `location = /api/payments/razorpay/callback { try_files /index.html =404; }` placed before the `/api` proxy rule), otherwise it is forwarded to the backend, which has no controller for it.
   - **recommended:** set `payment.razorpay.callback-url` to `http://localhost:4200/payment-result` (or `https://<your-ngrok-host>/payment-result`). No special server rules needed.
2. **Security rule for the status call.** `SecurityConfigForStatelessAuthentication` of the payment service has rules for `POST /api/payments/orders/**` and the webhook, but none for `GET /api/payments/orders/{orderId}`. In Spring Security 6 a request with no matching rule is denied, so the status call will most likely return 401/403. I could not run your payment service, so check with:
   `curl -i -H "Authorization: Bearer <token>" http://localhost:8082/api/payments/orders/<orderId>`
   If it is rejected, add one line next to the existing matchers:
   ```java
   .requestMatchers(HttpMethod.GET, "/api/payments/orders/*").authenticated()
   ```
3. **Ownership (recommended follow-up).** `PaymentService.getStatus(orderId)` does not check who is asking, so any signed-in customer who knows an order id can read its payment status (amount, payment reference). The link-creation path already protects this by calling the order service with the caller's token; do the same in `getStatus`.
4. If the UI and payment service run on different origins in production, set `paymentApiBaseUrl` in `environment.ts` and enable CORS on the payment service for the UI origin (or route both behind one gateway, the simpler choice).

## Try every screen without Razorpay (mock API)

`npm run mock` (also answers as the payment service on :8082) and `npm start`, sign in as `cust@shop.test`, then open:

| URL | Shows |
|---|---|
| `/payment-result?orderId=demo-paid` | success |
| `/payment-result?orderId=demo-slow` | pending, flips to success after about 6 s |
| `/payment-result?orderId=demo-pending` | pending (and "still waiting" after 45 s) |
| `/payment-result?orderId=demo-reconcile` | verifying |
| `/payment-result?orderId=demo-expired` / `demo-cancelled` / `demo-linkfail` | failure variants |
| `/payment-result?orderId=demo-nope` / `demo-forbidden` | not found / another account |
| `/api/payments/razorpay/callback?orderId=demo-paid&razorpay_payment_link_status=paid&razorpay_signature=x` | the exact Razorpay URL shape |
