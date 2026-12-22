/**
 * Dev-server proxy. Order matters: the first matching path wins.
 *
 *   ORDER_API   order service   (default http://localhost:8080)
 *   PAYMENT_API payment service (default http://localhost:8082)
 */
const ORDER_API = process.env.ORDER_API || 'http://localhost:8080';
const PAYMENT_API = process.env.PAYMENT_API || 'http://localhost:8082';
const AI_API = process.env.AI_API || 'http://localhost:8085';
const common = { secure: false, changeOrigin: true };

module.exports = {
  // Razorpay sends the customer's BROWSER here after paying (callback-url + ?orderId=...). No backend serves this
  // path: the Angular app does (PaymentResultComponent). So a page navigation gets index.html instead of being proxied.
  '/api/payments/razorpay/callback': {
    target: ORDER_API,
    ...common,
    bypass: (req) => ((req.headers.accept || '').includes('text/html') ? '/index.html' : undefined),
  },

  // AI assistant must be matched before the general /api Order Service route.
  '/api/chat': { target: AI_API, ...common },

  // Payment service: GET /api/payments/orders/{orderId} (status), POST .../link
  '/api/payments': { target: PAYMENT_API, ...common },

  // Order service
  '/api': { target: ORDER_API, ...common },
  '/auth': { target: ORDER_API, ...common },
  '/admin': { target: ORDER_API, ...common },
};
