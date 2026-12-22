import { CurrencyPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, DOCUMENT, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api';
import { AuthService } from '../../core/auth.service';
import { CartService } from '../../core/cart.service';
import { checkoutKeyFor, resetCheckoutKey } from '../../core/checkout-key';
import { CustomerService } from '../../core/customer.service';
import { Address } from '../../core/models';
import { OrderService } from '../../core/order.service';

@Component({
  selector: 'app-checkout',
  imports: [CurrencyPipe, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="page">
      <h1 class="title">Checkout</h1>
      @if (cart.lines().length === 0) {
        <div class="panel empty"><h3>Nothing to check out</h3><p>Your cart is empty.</p><a class="btn btn-primary" routerLink="/">Browse products</a></div>
      } @else {
        <div class="layout">
          <div class="stack">
            <div class="panel panel-pad">
              <h2>Delivering to</h2>
              @if (address(); as a) {
                <p class="addr">{{ a.addressLine1 }}@if (a.addressLine2) {, {{ a.addressLine2 }}}<br>{{ a.city }}, {{ a.state }} {{ a.postalCode }}<br>{{ a.country }}</p>
              } @else if (addressLoading()) {
                <p class="muted">Loading your address…</p>
              } @else {
                <p class="muted">No saved address found on your account.</p>
              }
            </div>
            <div class="panel">
              <h2 class="head">Review items</h2>
              @for (l of cart.lines(); track l.productId) {
                <div class="line">
                  <span class="grow">{{ l.name }} <span class="muted">× {{ l.quantity }}</span></span>
                  <span class="num">{{ l.price * l.quantity | currency: 'INR' }}</span>
                </div>
              }
            </div>
          </div>

          <aside class="panel panel-pad summary">
            <h2>Payment</h2>
            <p class="muted small">You will be redirected to Razorpay to pay securely. Your order is confirmed once the payment succeeds.</p>
            <hr class="divider">
            <div class="row between total"><span>Total</span><span class="num">{{ cart.subtotal() | currency: 'INR' }}</span></div>
            @if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }
            <button class="btn btn-primary btn-block" (click)="placeOrder()" [disabled]="placing()">
              @if (placing()) { <span class="spinner"></span> Placing order… } @else { Place order and pay }
            </button>
            <a routerLink="/cart" class="btn btn-ghost btn-block">Back to cart</a>
          </aside>
        </div>
      }
    </section>
  `,
  styles: [`
    .title { margin-bottom: 18px; }
    .layout { display: grid; grid-template-columns: minmax(0, 1fr) 340px; gap: 20px; align-items: start; }
    .head { padding: 18px 20px 6px; } .addr { margin-top: 8px; line-height: 1.6; }
    .line { display: flex; gap: 12px; padding: 12px 20px; border-top: 1px solid var(--line); } .grow { flex: 1; }
    .between { justify-content: space-between; } .total { font-size: 1.15rem; font-weight: 700; }
    .summary { display: flex; flex-direction: column; gap: 10px; position: sticky; top: 78px; }
    @media (max-width: 860px) { .layout { grid-template-columns: 1fr; } .summary { position: static; } }
  `],
})
export class CheckoutComponent {
  private readonly orders = inject(OrderService);
  private readonly customers = inject(CustomerService);
  private readonly auth = inject(AuthService);
  private readonly document = inject(DOCUMENT);
  readonly cart = inject(CartService);

  readonly placing = signal(false);
  readonly error = signal('');
  readonly address = signal<Address | null>(null);
  readonly addressLoading = signal(true);

  constructor() {
    const id = this.auth.userId();
    if (!id) { this.addressLoading.set(false); return; }
    this.customers.details(id).subscribe({
      next: d => { this.address.set(d.addressDetails?.[0] ?? null); this.addressLoading.set(false); },
      error: () => this.addressLoading.set(false),
    });
  }

  placeOrder(): void {
    const customerId = this.auth.userId();
    if (!customerId) { this.error.set('Your session is missing a customer id. Please sign in again.'); return; }
    if (this.placing()) return;
    this.placing.set(true);
    this.error.set('');

    const items = this.cart.lines().map(l => ({ productId: l.productId, quantity: l.quantity }));
    const key = checkoutKeyFor(this.cart.signature());

    this.orders.place(customerId, items, key).subscribe({
      next: ({ order, payment }) => {
        this.cart.clear();
        resetCheckoutKey();
        if (payment?.paymentUrl) {
          // Leave the SPA for Razorpay's hosted page; it sends the customer back to /payment-result?orderId=...
          this.document.location.assign(payment.paymentUrl);
        } else {
          this.document.location.assign(`/order-success?orderId=${encodeURIComponent(order.orderId)}`);
        }
      },
      error: err => {
        this.placing.set(false);
        this.error.set(errorMessage(err, 'We could not place your order. Please try again.'));
      },
    });
  }
}
