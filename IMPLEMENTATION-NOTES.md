# Shopwave AI Assistant integration update

This archive contains the updated source for all four uploaded projects.

## What changed

### Angular (`shopwave`)
- Added a floating Shopwave Assistant on the homepage product listing only.
- Chat is shown only to signed-in customers.
- Added message history, loading/error states, and a conversation ID.
- Calls `/api/chat`; the existing auth interceptor forwards the customer's JWT.
- Added `/api/chat` to the Angular development proxy, routed to AI Service on port 8085.

### AI Customer Support Service
- Extended the existing Spring AI `ChatClient` instead of replacing the service.
- Added tools for customer order listing, order details, payment status, and product search.
- The LLM receives safe order summaries/details, not internal order IDs or customer IDs.
- Added Redis-backed serial-number selection state, scoped to the verified JWT subject and conversation ID, with a 30-minute TTL.
- Added chat history input and customer-only endpoint authorization.
- Added environment-based JWT, Ollama, service URL, and Redis configuration.

### Order Service
- Fixed `GET /api/orders/get/{orderId}` to enforce ownership in the database query.
- Added a customer-scoped service lookup using the existing repository query.
- Sorted the customer's `/api/orders/my` results newest first.

### Payment Service
- Payment status now verifies that the JWT caller owns the order before returning payment details.
- Payment-link creation now verifies order ownership and pending order status before returning an existing link.
- Removed hardcoded DB, JWT, and Razorpay secret defaults from application configuration.

## Local run order

1. Start MySQL, Kafka, and Redis.
2. Set environment variables from each service's `.env.example` in the relevant IDE run configuration. Use the same newly generated `JWT_SECRET` in Order Service, Payment Service, and AI Service.
3. Start Order Service (8080).
4. Start Payment Service (8082).
5. Start Ollama, pull a tool-capable model (the sample configuration uses `qwen3:4b`), and start AI Service (8085).
6. Start Angular with `npm ci` and `npm start`.

The Angular proxy routes `/api/chat` to AI Service and the remaining `/api` routes to Order Service.

## Important security action

The uploaded source contained credential-like values in configuration files. They have been removed from the updated source and replaced with environment variables. Treat the original values as exposed and rotate the JWT signing secret, Razorpay API key/secret, Razorpay webhook secret, and database password before using the system again. Do not reuse the values from the original archive.

## Validation status

YAML and JSON configuration syntax was checked. TypeScript source parsing was attempted, but Angular packages were not installed because npm registry access was unavailable. Gradle compilation could not run because the wrapper distributions could not be downloaded in this environment. Payment Service Maven tests were not run because Maven is not available here. Please run the builds and integration tests locally before deployment.
