# Shopwave: Angular storefront and admin for the Spring Boot order service

Angular 21 (standalone components, signals, lazy routes, functional guards and interceptors). No UI library; the design
system is plain SCSS in `src/styles.scss`.

## Run it

1. Backend: use the **updated `order-service`** that came with this UI (see its `CHANGES.md`; it adds product
   delete, search/sort, product images, `POST /api/orders/pay/{id}` and several fixes) and your payment service.
   Order service on `:8080`, payment service on `:8082`.
2. Payment redirect: Razorpay sends the browser to `callback-url?orderId=...`. The UI handles both `/payment-result` (recommended
   `payment.razorpay.callback-url=http://localhost:4200/payment-result`) and your current `/api/payments/razorpay/callback`. It then reads
   `GET /api/payments/orders/{orderId}` from the payment service and shows success, failure or pending. Details, file list and the
   one security rule the payment service needs: **`docs/PAYMENT-REDIRECT.md`**.
3. UI:
```bash
npm install
npm start          # http://localhost:4200 (proxy.conf.js: /api/payments -> :8082, /api, /auth, /admin -> :8080)
```

**No backend handy** (MySQL / Redis / Kafka misbehaving before the interview)? Demo with the mock API:
```bash
npm run mock       # terminal 1: API on :8080 and payment service on :8082 (seed products already have images)
npm start          # terminal 2
```
Logins: `cust@shop.test / pass1234`, `admin@shop.test / admin123`. In the mock, "paying" flips the order to PAID after the
success page has polled it a few times.

## Features

| Area | What it does |
|---|---|
| Public | Product list with images, server-side search, sort and pagination; product detail |
| Customer | Registration (with address), JWT login, cart (with thumbnails), checkout to Razorpay, payment result page (success / failure / pending, driven by the payment service), order history (filter, pagination, pay now, cancel), profile |
| Admin (`/manage`) | Dashboard with KPIs (`/admin/dashboard`) and live orders (10 s auto-refresh, server-side status filter, page size, pagination, expandable rows, new-order highlight). Product create / edit / delete, **with image upload** |

### Product images
Admins add an image in the product dialog: drag and drop or choose a file, instant preview, upload progress bar, client-side
type/size check (JPEG, PNG, WebP, max 5 MB) plus the real check on the server. If the image step fails after the product
was saved, the dialog stays open on that product so the admin can fix the file and save again without creating a duplicate.
Products without an image (or whose image fails to load) show a coloured initials tile, never a broken-image icon.
Images are plain public URLs (`/api/product/{id}/image?v=...`), so `<img>` works and browsers cache them for a year; the `?v=` part changes when an image is replaced.

## Structure

```
src/app
  core/      models, auth (JWT + /me), interceptors, guards, API services, cart, toast, confirm
  shared/    pagination, status badge, product image, toast host, confirm dialog
  layout/    storefront shell, admin layout
  features/  auth, shop, admin  (each page is a lazy-loaded standalone component)
mock-api/    dependency-free Node mock of the backend contract (used for demos and browser tests)
```

## Design decisions worth explaining in the interview

- **Auth**: `/auth/login` returns only a token. The UI reads roles and e-mail from the JWT and, for customers, calls `GET /api/customer/me` once
  to learn the customer id and name (stored next to the token and validated against the token's e-mail). A timer logs out at expiry; the interceptor
  attaches `Authorization` and handles 401 globally; `returnUrl` must be an in-app path. Trade-off: `localStorage` is reachable by XSS; the alternative is an HttpOnly cookie plus CSRF protection.
- **Guards** (`customerGuard`, `adminGuard`, `shopperGuard`, `guestGuard`) are UX only. The backend enforces roles and ownership.
- **Routes**: the admin UI lives under `/manage` so it never collides with the backend's `/admin/**` API when the page is refreshed.
- **State**: signals for local state and the cart (persisted synchronously, because checkout navigates away to Razorpay immediately).
  RxJS only where it earns its place: `switchMap` cancels stale search/paging requests; one `timer` + `switchMap` loop drives the live dashboard.
- **Resilient paging**: `toPageResponse()` accepts the different JSON shapes Spring produces for a `Page`.
- **Idempotent checkout**: one `Idempotency-Key` per distinct cart, so double clicks, refreshes and retries return the same order.
- **Payments**: the Razorpay redirect is not proof of payment. The result page ignores the `razorpay_*` query values, asks the payment service for the real status, polls while it is pending, treats `NEEDS_RECONCILIATION` as "verifying" (never a failure, never "pay again"), and tolerates transient errors.
- **Images**: stored behind a `ProductImageStorage` interface on the backend (local disk now, S3 later), type detected from magic bytes, SVG refused, files named by UUID.
- **Performance and a11y**: lazy routes, OnPush everywhere, lazy-loaded images, native `<dialog>`, labelled controls, keyboard-expandable rows, reduced-motion support.

## Honest limits (say them before they ask)

- "Live" is polling, not push (upgrade path: SSE / WebSocket fed by the same Kafka events).
- One image per product, no resizing or thumbnails yet (next step: generate a thumbnail on upload).
- The order API takes no delivery address, so checkout shows the saved address but cannot choose another.
- Order history is fetched whole and paged in the browser.
- Cancelling an order does not close its Razorpay payment link (backend follow-up, noted in `CHANGES.md`).

## Tested

Production build, plus a 40-check browser run (Chromium via Playwright) against the mock API through `ng serve` and its proxy: browsing, search, sort, pagination,
images and fallbacks, cart, registration (including 409), login, checkout and payment polling, cancel / pay-now rules, role guards and deep-link refresh,
dashboard paging and filters, product create / edit / replace / remove image / delete, a fake image rejected by the server, and mobile layout.
The real Spring Boot service was not started in this environment.

## Scripts

`npm start` dev server · `npm run build` production build (`dist/`) · `npm run mock` mock API
