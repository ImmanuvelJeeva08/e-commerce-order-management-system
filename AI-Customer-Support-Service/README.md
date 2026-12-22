# Shopwave AI Customer Support Service

This service adds a homepage AI assistant to the Shopwave Angular storefront.

## Implemented capabilities

- Customer-authenticated chat at `POST /api/chat`.
- Spring AI `ChatClient` with the Ollama chat model.
- Product catalogue search through the public Order Service catalogue API.
- Customer order history through `GET /api/orders/my`.
- Order details through the ownership-protected `GET /api/orders/get/{orderId}` endpoint.
- Payment status through the Payment Service, which verifies order ownership with the Order Service.
- Numbered order selection stored in Redis for 30 minutes and scoped to the verified JWT subject plus conversation ID.
- Client-supplied chat history is used only as conversation context. It is never used for customer identity or authorization.

## Local configuration

Set the same `JWT_SECRET` in Order Service, Payment Service, and this service. It must be at least 32 characters and should be generated randomly. Configure:

```text
AI_SERVICE_PORT=8085
JWT_SECRET=<same random secret used by Order Service and Payment Service>
OLLAMA_BASE_URL=http://localhost:11434
OLLAMA_MODEL=qwen3:4b
ORDER_SERVICE_BASE_URL=http://localhost:8080
PAYMENT_SERVICE_BASE_URL=http://localhost:8082
REDIS_HOST=localhost
REDIS_PORT=6379
```

Start Ollama and pull a model that supports tool calling, for example:

```bash
ollama pull qwen3:4b
```

Start Redis, Order Service, Payment Service, and then this service.

## Angular development proxy

The Shopwave Angular proxy maps `/api/chat` to `http://localhost:8085` before the general `/api` route maps to Order Service. The existing auth interceptor attaches the customer's bearer token to this request.

## Order selection workflow

1. Customer asks to see orders.
2. Assistant asks whether they want latest, oldest, or all when the range is ambiguous.
3. The AI tool retrieves the authenticated customer's orders and returns a numbered list.
4. The service stores the serial-number-to-order-ID mapping in Redis.
5. When the customer selects a number, the tool resolves that number server-side and calls the Order Service.
6. Order Service independently validates ownership using the original customer JWT.

The AI model never receives the order ID mapping and cannot supply a customer ID to authorize an order lookup.

## Important limitations

- The current order-list tool returns at most 20 orders per request.
- Store-policy/FAQ retrieval (RAG), delivery tracking, returns/refund initiation, and payment-link creation are not implemented yet. The assistant must not invent these details.
- The Angular chat history is kept in the active browser component. Reloading the page starts a new conversation.
- Run the Gradle and Angular builds locally before deployment; this environment could not download the Gradle wrapper distributions because outbound network access was unavailable.
