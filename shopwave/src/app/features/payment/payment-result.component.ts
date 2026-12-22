import { CurrencyPipe, Location } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DOCUMENT, DestroyRef, OnInit, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api';
import { PAYMENT_OUTCOME, PaymentStatusResponse } from '../../core/models';
import { OrderService } from '../../core/order.service';
import { PaymentService } from '../../core/payment.service';

const POLL_MS = 3000;            // how often to ask the payment service while the payment is still pending
const MAX_POLLS = 15;            // ~45 seconds of automatic checking, then the customer decides ("Check again")
const MAX_CONSECUTIVE_ERRORS = 3;

type Screen = 'loading' | 'success' | 'pending' | 'failure' | 'notfound' | 'forbidden' | 'error' | 'missing';

/**
 * Landing page after Razorpay. Razorpay sends the browser to
 *   <callback-url>?orderId=...&razorpay_payment_id=...&razorpay_payment_link_status=paid&razorpay_signature=...
 * We take the orderId, ask the payment service what really happened (GET /api/payments/orders/{orderId}) and show
 * success, failure or pending. The Razorpay parameters in the URL are NOT trusted: the signature can only be checked
 * with the secret, which lives on the server, and the webhook is what actually marks a payment PAID.
 */
@Component({
  selector: 'app-payment-result',
  imports: [CurrencyPipe, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="page wrap">
      <div class="panel panel-pad card" role="status" aria-live="polite">
        @switch (screen()) {

          @case ('loading') {
            <div class="icon wait"><span class="spinner big"></span></div>
            <h1>Checking your payment</h1>
            <p class="muted">One moment please.</p>
          }

          @case ('success') {
            <div class="icon ok" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="34" height="34" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12.5l4.5 4.5L19 7.5"/></svg>
            </div>
            <h1>Payment successful</h1>
            <p class="muted">Thank you. We have received your payment and your order is confirmed.</p>
          }

          @case ('pending') {
            @if (payment()?.status === 'NEEDS_RECONCILIATION') {
              <div class="icon info" aria-hidden="true">
                <svg viewBox="0 0 24 24" width="32" height="32" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>
              </div>
              <h1>We are verifying your payment</h1>
              <p class="muted">Your bank is taking longer than usual to confirm. <strong>Please do not pay again.</strong> We will update your order as soon as the payment is confirmed.</p>
            } @else if (timedOut()) {
              <div class="icon info" aria-hidden="true">
                <svg viewBox="0 0 24 24" width="32" height="32" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>
              </div>
              <h1>Still waiting for confirmation</h1>
              <p class="muted">This is taking longer than expected. If money was deducted it will be matched to your order shortly, so you do not need to pay again. Check again in a moment or see the status under My orders.</p>
            } @else {
              <div class="icon wait"><span class="spinner big"></span></div>
              <h1>Confirming your payment</h1>
              <p class="muted">This usually takes a few seconds. Please keep this page open.</p>
              @if (gatewayStatus() === 'paid') {
                <p class="note small">Razorpay reports that your payment was received. We are waiting for the final confirmation.</p>
              }
            }
          }

          @case ('failure') {
            <div class="icon bad" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="34" height="34" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round"><path d="M6 6l12 12M18 6L6 18"/></svg>
            </div>
            <h1>{{ failure().title }}</h1>
            <p class="muted">{{ failure().text }}</p>
          }

          @case ('notfound') {
            <div class="icon info" aria-hidden="true">?</div>
            <h1>We could not find this payment</h1>
            <p class="muted">There is no payment on record for this order. If you were charged, contact support with your order id.</p>
          }

          @case ('forbidden') {
            <div class="icon bad" aria-hidden="true">!</div>
            <h1>This payment belongs to another account</h1>
            <p class="muted">Sign in with the account that placed the order to see its payment status.</p>
          }

          @case ('error') {
            <div class="icon bad" aria-hidden="true">!</div>
            <h1>We could not check your payment</h1>
            <p class="muted">{{ errorText() }}</p>
            <p class="muted small">Your payment is not affected. Try again in a moment.</p>
          }

          @case ('missing') {
            <div class="icon info" aria-hidden="true">?</div>
            <h1>Nothing to show here</h1>
            <p class="muted">This page opens after you pay on Razorpay and needs an order reference. You can find your orders and their status below.</p>
          }
        }

        @if (payment(); as p) {
          @if (screen() !== 'loading') {
            <div class="summary">
              <div class="row between"><span class="muted small">{{ screen() === 'success' ? 'Amount paid' : 'Amount' }}</span><span class="num strong">{{ p.amountPaise / 100 | currency: p.currency }}</span></div>
              <div class="row between"><span class="muted small">Order</span><span class="mono">{{ p.orderId }}</span></div>
              @if (p.providerPaymentId) {
                <div class="row between"><span class="muted small">Payment reference</span><span class="mono">{{ p.providerPaymentId }}</span></div>
              }
            </div>
          }
        }

        @if (retryError()) { <div class="alert alert-error retry" role="alert">{{ retryError() }}</div> }

        <div class="row actions">
          @switch (screen()) {
            @case ('success') {
              <a class="btn btn-primary" routerLink="/orders">View my orders</a>
              <a class="btn btn-ghost" routerLink="/">Continue shopping</a>
            }
            @case ('pending') {
              <button class="btn btn-primary" (click)="recheck()" [disabled]="checking()">
                @if (checking()) { <span class="spinner"></span> } Check again
              </button>
              <a class="btn" routerLink="/orders">View my orders</a>
            }
            @case ('failure') {
              <button class="btn btn-primary" (click)="retryPayment()" [disabled]="retrying()">
                @if (retrying()) { <span class="spinner"></span> } Try payment again
              </button>
              <a class="btn" routerLink="/orders">View my orders</a>
              <a class="btn btn-ghost" routerLink="/">Back to shop</a>
            }
            @case ('error') {
              <button class="btn btn-primary" (click)="recheck()" [disabled]="checking()">Try again</button>
              <a class="btn" routerLink="/orders">View my orders</a>
            }
            @default {
              <a class="btn btn-primary" routerLink="/orders">View my orders</a>
              <a class="btn btn-ghost" routerLink="/">Continue shopping</a>
            }
          }
        </div>
      </div>
    </section>
  `,
  styles: [`
    .wrap { display: flex; justify-content: center; }
    .card { width: min(560px, 100%); text-align: center; }
    .icon { width: 64px; height: 64px; border-radius: 50%; display: grid; place-items: center; margin: 4px auto 16px; font-size: 1.6rem; font-weight: 700; }
    .icon.ok { background: var(--ok-tint); color: var(--ok); } .icon.bad { background: var(--danger-tint); color: var(--danger); }
    .icon.wait, .icon.info { background: var(--info-tint); color: var(--info); }
    .big { width: 26px; height: 26px; border-width: 3px; }
    h1 { font-size: 1.4rem; margin-bottom: 6px; }
    .note { margin-top: 12px; padding: 8px 12px; background: var(--info-tint); color: #214a8f; border-radius: 8px; }
    .summary { text-align: left; margin: 22px 0 6px; background: #f8fafa; border: 1px solid var(--line); border-radius: var(--radius); padding: 14px 16px; display: flex; flex-direction: column; gap: 8px; }
    .between { justify-content: space-between; gap: 16px; } .mono { word-break: break-all; text-align: right; }
    .retry { margin: 16px 0 0; text-align: left; }
    .actions { justify-content: center; margin-top: 22px; }
  `],
})
export class PaymentResultComponent implements OnInit {
  private readonly payments = inject(PaymentService);
  private readonly orders = inject(OrderService);
  private readonly location = inject(Location);
  private readonly document = inject(DOCUMENT);

  /** ?orderId=... (route and query params arrive as inputs through withComponentInputBinding). */
  readonly orderId = input<string | undefined>();
  /** Razorpay's own claim. Only used to word the "pending" message, never to decide the outcome. */
  readonly gatewayStatus = input<string | undefined>(undefined, { alias: 'razorpay_payment_link_status' });

  readonly payment = signal<PaymentStatusResponse | null>(null);
  private readonly problem = signal<'notfound' | 'forbidden' | 'error' | null>(null);
  readonly errorText = signal('');
  readonly timedOut = signal(false);
  readonly checking = signal(false);
  readonly retrying = signal(false);
  readonly retryError = signal('');

  readonly screen = computed<Screen>(() => {
    if (!this.orderId()) return 'missing';
    const problem = this.problem();
    if (problem) return problem;
    const p = this.payment();
    if (!p) return 'loading';
    return PAYMENT_OUTCOME[p.status] ?? 'pending';     // a status this UI does not know yet is treated as "still pending"
  });

  readonly failure = computed(() => {
    switch (this.payment()?.status) {
      case 'EXPIRED':
        return { title: 'Payment link expired', text: 'The payment window closed before the payment was completed. No payment was received for this order.' };
      case 'CANCELLED':
        return { title: 'Payment cancelled', text: 'This payment was cancelled and no money was taken.' };
      default:
        return { title: 'We could not start your payment', text: 'Something went wrong while preparing the payment page. No money was taken. Please try again.' };
    }
  });

  private attempts = 0;
  private errors = 0;
  private timer?: ReturnType<typeof setTimeout>;

  constructor() {
    inject(DestroyRef).onDestroy(() => clearTimeout(this.timer));
  }

  ngOnInit(): void {
    const id = this.orderId();
    if (!id) return;
    // Drop Razorpay's signature and payment ids from the address bar and history; the page only needs the order id.
    this.location.replaceState('/payment-result', `orderId=${encodeURIComponent(id)}`);
    this.check();
  }

  /** Manual retry: also restarts the automatic polling. */
  recheck(): void {
    this.attempts = 0;
    this.errors = 0;
    this.timedOut.set(false);
    this.problem.set(null);
    this.check();
  }

  retryPayment(): void {
    this.retrying.set(true);
    this.retryError.set('');
    this.orders.paymentLink(this.orderId()!).subscribe({
      next: link => this.document.location.assign(link.paymentUrl),
      error: (err: unknown) => {
        this.retrying.set(false);
        const status = err instanceof HttpErrorResponse ? err.status : 0;
        this.retryError.set(status === 404 || status === 409
          ? 'This order can no longer be paid. Please add the items to your cart again and place a new order.'
          : errorMessage(err, 'Could not open the payment page.'));
      },
    });
  }

  private check(): void {
    clearTimeout(this.timer);
    this.checking.set(true);
    this.payments.status(this.orderId()!).subscribe({
      next: p => {
        this.checking.set(false);
        this.errors = 0;
        this.problem.set(null);
        this.payment.set(p);
        if ((PAYMENT_OUTCOME[p.status] ?? 'pending') === 'pending') this.scheduleNext();
      },
      error: (err: unknown) => {
        this.checking.set(false);
        this.handleError(err);
      },
    });
  }

  private scheduleNext(): void {
    if (++this.attempts >= MAX_POLLS) { this.timedOut.set(true); return; }
    this.timer = setTimeout(() => this.check(), POLL_MS);
  }

  private handleError(err: unknown): void {
    const status = err instanceof HttpErrorResponse ? err.status : 0;
    if (status === 404) { this.problem.set('notfound'); return; }
    if (status === 403) { this.problem.set('forbidden'); return; }
    if (status === 401) return;     // the interceptor signs out and sends the customer to /login, which returns to this page
    if (++this.errors < MAX_CONSECUTIVE_ERRORS) {   // a blip while polling should not turn a good payment into an error page
      this.timer = setTimeout(() => this.check(), POLL_MS);
      return;
    }
    this.errorText.set(errorMessage(err, 'We could not check your payment status.'));
    this.problem.set('error');
  }
}
