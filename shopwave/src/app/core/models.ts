/** Shapes mirror the Spring Boot DTOs (see backend-patch/ for the few additions). */

export interface ApiResponse<T> { message: string; data: T; }

export interface PageResponse<T> {
  content: T[];
  page: number;          // 0-based
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Product {
  uuid: string;
  name: string;
  price: number;
  stockAvailable: number;
  /** Relative URL such as /api/product/{id}/image?v=..., or null when the product has no image. */
  imageUrl?: string | null;
  dateCreated?: string;
  dateModified?: string;
}
export interface ProductInput { uuid?: string; name: string; price: number; stockAvailable: number; }

export type OrderStatus = 'CREATED' | 'PENDING_PAYMENT' | 'PAID' | 'PAYMENT_FAILED' | 'PAYMENT_EXPIRED' | 'PAYMENT_CANCELLED' | 'CANCELLED';

export interface OrderItem {
  productId: string;
  productName: string;
  quantity: number;
  price: number;
  totalPrice: number;
}
export interface Order {
  currency?: string;
  orderId: string;
  customerId: string;
  orderStatus: OrderStatus;
  items: OrderItem[];
  totalAmount: number;
  dateCreated: string;
}
export interface AdminOrder extends Order { customerName: string; customerEmail: string; }

export interface PaymentLink {
  paymentId: string;
  orderId: string;
  providerLinkId: string;
  paymentUrl: string;
  amountPaise: number;
  currency: string;
  status: string;
}
export interface Checkout { order: Order; payment: PaymentLink; }

export interface Address {
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state: string;
  country: string;
  postalCode: string;
}
export interface CurrentUser { uuid: string; name: string; email: string; mobileNumber: string; role: string; }
export interface UserProfile { uuid: string; name: string; email: string; mobileNumber: string; }
export interface CustomerDetails {
  userDetails: UserProfile;
  orderDetails: Order[];
  addressDetails: Address[];
}
export interface RegisterPayload {
  name: string; email: string; mobileNumber: string; password: string; addresses: Address[];
}

/** GET /admin/dashboard */
export interface AdminDashboard {
  totalOrders: number;
  pendingOrders: number;
  totalProducts: number;
  paidRevenue: number;
  lowStockProducts?: number;
  ordersByStatus?: Partial<Record<OrderStatus, number>>;
}

export const ORDER_STATUS_LABEL: Record<OrderStatus, string> = {
  CREATED: 'Created',
  PENDING_PAYMENT: 'Awaiting payment',
  PAID: 'Paid',
  PAYMENT_FAILED: 'Payment failed',
  PAYMENT_EXPIRED: 'Payment expired',
  PAYMENT_CANCELLED: 'Payment cancelled',
  CANCELLED: 'Cancelled',
};
export const LOW_STOCK_THRESHOLD = 5;

// ---------------------------------------------------------------- payment service

/** Mirrors the payment service's PaymentStatus enum. */
export type PaymentStatus =
  | 'CREATING' | 'PAYMENT_PENDING' | 'LINK_CREATION_FAILED' | 'PAID' | 'EXPIRED' | 'CANCELLED' | 'NEEDS_RECONCILIATION';

/** GET /api/payments/orders/{orderId} (returned as-is, not wrapped in {message, data}). */
export interface PaymentStatusResponse {
  paymentId: string;
  orderId: string;
  providerPaymentId: string | null;
  status: PaymentStatus;
  amountPaise: number;
  currency: string;
}

/** What the customer should see for each payment status. */
export type PaymentOutcome = 'success' | 'pending' | 'failure';
export const PAYMENT_OUTCOME: Record<PaymentStatus, PaymentOutcome> = {
  PAID: 'success',
  CREATING: 'pending',
  PAYMENT_PENDING: 'pending',
  NEEDS_RECONCILIATION: 'pending',   // money may have moved; the server is still verifying: never tell the customer to pay again
  EXPIRED: 'failure',
  CANCELLED: 'failure',
  LINK_CREATION_FAILED: 'failure',
};


// ---------------------------------------------------------------- configurable admin dashboard widgets

export type DashboardWidgetChartType = 'GRID_TABLE' | 'KPI' | 'BAR';

export interface DashboardWidget {
  uuid: string;
  title: string;
  description: string;
  querySql: string;
  chartType: DashboardWidgetChartType;
  gridColumns: number;
  displayOrder: number;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface DashboardWidgetRequest {
  title: string;
  description: string;
  querySql: string;
  chartType: DashboardWidgetChartType;
  gridColumns: number;
  displayOrder: number;
  active: boolean;
}

export interface DashboardWidgetQueryResult {
  columns: string[];
  rows: Record<string, unknown>[];
  rowCount: number;
  truncated: boolean;
  executedAt: string;
}
