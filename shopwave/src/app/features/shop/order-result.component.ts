import { CurrencyPipe, DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, DOCUMENT, OnInit, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api';
import { Order } from '../../core/models';
import { OrderService } from '../../core/order.service';

type Phase = 'confirming' | 'paid' | 'failed' | 'timeout' | 'error';

const POLL_MS = 2500;
const MAX_POLLS = 12;   // ~30 seconds, then we stop and tell the user to check "My orders"

/**
 * Razorpay redirects the browser here (callback URL = /payment-result?orderId=...).
 * That redirect is NOT proof of payment, so we never trust the query string:
 * the order is marked PAID by the payment webhook -> Kafka -> order service, and we poll the order until it flips.
 */
@Component({
  selector: 'app-order-result',
  imports: [CurrencyPipe, DatePipe, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="page wrap">
      <div class="panel panel-pad card">
        @switch (phase()) {
          @case ('confirming') {
            <div class="icon wait"><span class="spinner big"></span></div>
            <h1>Confirming your payment</h1>
            <p class="muted">This usually takes a few seconds. Please keep this page open.</p>
          }
          @case ('paid') {
            <div class="icon ok" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="34" height="34" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12.5l4.5 4.5L19 7.5"/></svg>
            </div>
            <h1>Thank you, your order is confirmed</h1>
            <p class="muted">We have received your payment.</p>
          }
          @case ('failed') {
            <div class="icon bad" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="34" height="34" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round"><path d="M6 6l12 12M18 6L6 18"/></svg>
            </div>
            <h1>Payment did not go through</h1>
            <p class="muted">This order was cancelled and the items were released. Add them to your cart again to retry.</p>
          }
          @case ('timeout') {
            <div class="icon wait">…</div>
            <h1>Still waiting for confirmation</h1>
            <p class="muted">Your bank has not confirmed the payment yet. Check <a routerLink="/orders">My orders</a> in a minute; the status updates automatically.</p>
          }
          @case ('error') {
            <h1>We could not load this order</h1>
            <p class="muted">{{ error() }}</p>
          }
        }

        @if (order(); as o) {
          <div class="summary">
            <div class="row between small"><span class="muted">Order</span><span class="mono">{{ o.orderId }}</span></div>
            <div class="row between small"><span class="muted">Placed</span><span>{{ o.dateCreated | date: 'medium' }}</span></div>
            <hr class="divider">
            @for (i of o.items; track i.productId) {
              <div class="row between"><span>{{ i.productName }} <span class="muted">× {{ i.quantity }}</span></span><span class="num">{{ i.totalPrice | currency: 'INR' }}</span></div>
            }
            <hr class="divider">
            <div class="row between strong"><span>Total</span><span class="num">{{ o.totalAmount | currency: 'INR' }}</span></div>
          </div>
        }

        <div class="row actions">
          @if (phase() === 'timeout' && order()?.orderStatus === 'PENDING_PAYMENT') {
            <button class="btn btn-primary" (click)="retryPayment()" [disabled]="retrying()">Open payment page</button>
          }
          <a class="btn" [class.btn-primary]="phase() === 'paid'" routerLink="/orders">View my orders</a>
          <a class="btn btn-ghost" routerLink="/">Continue shopping</a>
        </div>
      </div>
    </section>
  `,
  styles: [`
    .wrap { display: flex; justify-content: center; }
    .card { width: min(560px, 100%); text-align: center; }
    .icon { width: 64px; height: 64px; border-radius: 50%; display: grid; place-items: center; margin: 4px auto 16px; font-size: 1.6rem; }
    .icon.ok { background: var(--ok-tint); color: var(--ok); } .icon.bad { background: var(--danger-tint); color: var(--danger); } .icon.wait { background: var(--info-tint); color: var(--info); }
    .big { width: 26px; height: 26px; border-width: 3px; }
    h1 { font-size: 1.4rem; margin-bottom: 6px; }
    .summary { text-align: left; margin: 22px 0 6px; background: #f8fafa; border: 1px solid var(--line); border-radius: var(--radius); padding: 14px 16px; }
    .between { justify-content: space-between; }
    .actions { justify-content: center; margin-top: 22px; }
  `],
})
export class OrderResultComponent implements OnInit {
  private readonly orders = inject(OrderService);
  private readonly router = inject(Router);
  private readonly document = inject(DOCUMENT);

  /** ?orderId=... (bound through withComponentInputBinding) */
  readonly orderId = input<string>();

  readonly phase = signal<Phase>('confirming');
  readonly order = signal<Order | null>(null);
  readonly error = signal('');
  readonly retrying = signal(false);
  private polls = 0;
  private timer?: ReturnType<typeof setTimeout>;

  constructor() {
    inject(DOCUMENT).defaultView?.addEventListener('pagehide', () => clearTimeout(this.timer));
  }

  ngOnInit(): void {
    if (!this.orderId()) { this.router.navigate(['/orders'], { replaceUrl: true }); return; }
    this.check();
  }

  private check(): void {
    this.orders.get(this.orderId()!).subscribe({
      next: o => {
        this.order.set(o);
        switch (o.orderStatus) {
          case 'PAID': this.phase.set('paid'); return;
          case 'PAYMENT_FAILED':
          case 'CANCELLED': this.phase.set('failed'); return;
          default:
            if (++this.polls >= MAX_POLLS) this.phase.set('timeout');
            else this.timer = setTimeout(() => this.check(), POLL_MS);
        }
      },
      error: err => { this.error.set(errorMessage(err, 'Order not found.')); this.phase.set('error'); },
    });
  }

  retryPayment(): void {
    this.retrying.set(true);
    this.orders.paymentLink(this.orderId()!).subscribe({
      next: p => this.document.location.assign(p.paymentUrl),
      error: err => { this.retrying.set(false); this.error.set(errorMessage(err)); this.phase.set('error'); },
    });
  }
}
