import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { API } from './api';
import { ApiResponse, Checkout, Order, PaymentLink } from './models';

export interface PlaceOrderItem { productId: string; quantity: number; }

@Injectable({ providedIn: 'root' })
export class OrderService {
  private readonly http = inject(HttpClient);
  private readonly base = `${API}/api/orders`;

  /** The Idempotency-Key makes retries / double clicks safe: the same key returns the same order. */
  place(customerId: string, items: PlaceOrderItem[], idempotencyKey: string): Observable<Checkout> {
    return this.http
      .post<ApiResponse<Checkout>>(`${this.base}/place`, { customerId, items },
        { headers: new HttpHeaders({ 'Idempotency-Key': idempotencyKey }) })
      .pipe(map(r => r.data));
  }

  get(orderId: string): Observable<Order> {
    return this.http.get<ApiResponse<Order>>(`${this.base}/get/${orderId}`).pipe(map(r => r.data));
  }

  /** The signed-in customer's own orders. */
  mine(): Observable<Order[]> {
    return this.http.get<ApiResponse<Order[]>>(`${this.base}/my`).pipe(map(r => r.data));
  }

  cancel(orderId: string): Observable<Order> {
    return this.http.post<ApiResponse<Order>>(`${this.base}/cancel/${orderId}`, {}).pipe(map(r => r.data));
  }

  /** Re-opens the Razorpay page of an order that is still waiting for payment. */
  paymentLink(orderId: string): Observable<PaymentLink> {
    return this.http.post<ApiResponse<PaymentLink>>(`${this.base}/pay/${orderId}`, {}).pipe(map(r => r.data));
  }
}
