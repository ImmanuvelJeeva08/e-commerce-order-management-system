/**
 * Base URL of the Spring Boot API.
 * Empty string = same origin. In development `ng serve` proxies /api, /auth and /admin
 * to the backend (see proxy.conf.json), so no CORS setup is needed locally.
 * For a deployed build set this to e.g. 'https://api.example.com' and enable CORS on the backend.
 */
export const environment = {
  apiBaseUrl: '',
  /**
   * Payment service base URL. Empty = same origin (in development the proxy sends /api/payments to :8082).
   * If you set this to a different origin, the payment service must allow CORS for the UI origin.
   */
  paymentApiBaseUrl: '',
  /** AI assistant API. Empty = same-origin dev proxy /api/chat. */
  aiApiBaseUrl: '',
};
