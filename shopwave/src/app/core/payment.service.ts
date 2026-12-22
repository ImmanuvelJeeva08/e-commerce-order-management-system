import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { PAYMENT_API } from './api';
import { PaymentStatusResponse } from './models';

@Injectable({ providedIn: 'root' })
export class PaymentService {
  private readonly http = inject(HttpClient);

  /**
   * Source of truth for "did the customer pay?". The query string Razorpay puts on the redirect
   * (razorpay_payment_link_status=paid, signature, ...) is only a hint: anyone can type it into the address bar.
   */
  status(orderId: string): Observable<PaymentStatusResponse> {
    const token = localStorage.getItem('shopwave.token');
    return this.http.get<PaymentStatusResponse>(`${PAYMENT_API}/api/payments/orders/${encodeURIComponent(orderId)}`,
      {
        headers: {
          Authorization: `Bearer ${token}`
        }
      });
  }
}
