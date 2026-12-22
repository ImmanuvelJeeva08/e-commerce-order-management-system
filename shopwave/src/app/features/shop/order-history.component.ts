import { CurrencyPipe, DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, DOCUMENT, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api';
import { ConfirmService } from '../../core/confirm.service';
import { Order, ORDER_STATUS_LABEL, OrderStatus } from '../../core/models';
import { OrderService } from '../../core/order.service';
import { ToastService } from '../../core/toast.service';
import { PaginationComponent } from '../../shared/pagination.component';
import { StatusBadgeComponent } from '../../shared/status-badge.component';

@Component({
  selector: 'app-order-history',
  imports: [CurrencyPipe, DatePipe, RouterLink, PaginationComponent, StatusBadgeComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="page">
      <div class="page-head">
        <h1>My orders</h1>
        <div class="chips" role="tablist" aria-label="Filter by status">
          <button class="chip" role="tab" [class.active]="filter() === null" (click)="setFilter(null)">All</button>
          @for (s of statuses; track s) {
            <button class="chip" role="tab" [class.active]="filter() === s" (click)="setFilter(s)">{{ label[s] }}</button>
          }
        </div>
      </div>

      @if (error()) { <div class="alert alert-error">{{ error() }}</div> }

      @if (loading()) {
        <div class="stack"><div class="skeleton" style="height: 130px"></div><div class="skeleton" style="height: 130px"></div></div>
      } @else if (pageItems().length === 0) {
        <div class="panel empty">
          <h3>{{ filter() ? 'No orders with this status' : 'No orders yet' }}</h3>
          <p>{{ filter() ? 'Try another filter.' : 'When you place an order it will appear here.' }}</p>
          @if (!filter()) { <a class="btn btn-primary" routerLink="/">Start shopping</a> }
        </div>
      } @else {
        <div class="stack">
          @for (o of pageItems(); track o.orderId) {
            <article class="panel order">
              <header class="oh">
                <div>
                  <div class="strong">Order <span class="mono">#{{ o.orderId.slice(0, 8) }}</span></div>
                  <div class="muted small">{{ o.dateCreated | date: 'medium' }}</div>
                </div>
                <app-status-badge [status]="o.orderStatus" />
              </header>
              <div class="items">
                @for (i of o.items; track i.productId) {
                  <div class="row between"><span>{{ i.productName }} <span class="muted">× {{ i.quantity }}</span></span><span class="num">{{ i.totalPrice | currency: 'INR' }}</span></div>
                }
              </div>
              <footer class="of">
                <div class="strong">Total <span class="num">{{ o.totalAmount | currency: 'INR' }}</span></div>
                <div class="row">
                  @if (o.orderStatus === 'PENDING_PAYMENT') {
                    <button class="btn btn-primary btn-sm" (click)="pay(o)" [disabled]="busy() === o.orderId">Pay now</button>
                  }
                  @if (o.orderStatus === 'PAID') {
                    <a class="btn btn-sm" [routerLink]="['/order-success']" [queryParams]="{ orderId: o.orderId }">View receipt</a>
                  }
                  @if (cancellable(o)) {
                    <button class="btn btn-sm" (click)="cancel(o)" [disabled]="busy() === o.orderId">Cancel order</button>
                  }
                </div>
              </footer>
            </article>
          }
        </div>
        <app-pagination [page]="page()" [size]="pageSize" [totalElements]="filtered().length" [totalPages]="totalPages()"
                        (pageChange)="page.set($event)" />
      }
    </section>
  `,
  styles: [`
    .order { overflow: hidden; }
    .oh { display: flex; justify-content: space-between; align-items: center; padding: 14px 18px; background: #fafbfb; border-bottom: 1px solid var(--line); }
    .items { padding: 14px 18px; display: flex; flex-direction: column; gap: 6px; }
    .between { justify-content: space-between; }
    .of { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; padding: 12px 18px; border-top: 1px solid var(--line); }
  `],
})
export class OrderHistoryComponent {
  private readonly orders = inject(OrderService);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(ConfirmService);
  private readonly document = inject(DOCUMENT);

  readonly label = ORDER_STATUS_LABEL;
  readonly statuses: OrderStatus[] = ['PENDING_PAYMENT', 'PAID', 'PAYMENT_FAILED', 'CANCELLED'];
  readonly pageSize = 5;

  readonly all = signal<Order[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly filter = signal<OrderStatus | null>(null);
  readonly page = signal(0);
  readonly busy = signal<string | null>(null);

  readonly filtered = computed(() => {
    const f = this.filter();
    return [...this.all()]
      .filter(o => !f || o.orderStatus === f)
      .sort((a, b) => b.dateCreated.localeCompare(a.dateCreated));
  });
  readonly totalPages = computed(() => Math.max(1, Math.ceil(this.filtered().length / this.pageSize)));
  readonly pageItems = computed(() => this.filtered().slice(this.page() * this.pageSize, (this.page() + 1) * this.pageSize));

  constructor() { this.load(); }

  setFilter(s: OrderStatus | null): void { this.filter.set(s); this.page.set(0); }

  cancellable(o: Order): boolean {
    // The backend only lets orders that are still waiting for payment be cancelled (paid orders need a refund flow).
    return o.orderStatus === 'CREATED' || o.orderStatus === 'PENDING_PAYMENT';
  }

  private load(): void {
    this.orders.mine().subscribe({
      next: list => { this.all.set(list); this.loading.set(false); },
      error: err => { this.error.set(errorMessage(err, 'Could not load your orders.')); this.loading.set(false); },
    });
  }

  pay(o: Order): void {
    this.busy.set(o.orderId);
    this.orders.paymentLink(o.orderId).subscribe({
      next: p => this.document.location.assign(p.paymentUrl),
      error: err => { this.busy.set(null); this.toast.show('error', errorMessage(err, 'Could not open the payment page.')); },
    });
  }

  async cancel(o: Order): Promise<void> {
    const ok = await this.confirm.ask({
      title: 'Cancel this order?',
      message: 'The items go back into stock. This cannot be undone.',
      confirmText: 'Cancel order', danger: true,
    });
    if (!ok) return;
    this.busy.set(o.orderId);
    this.orders.cancel(o.orderId).subscribe({
      next: updated => {
        this.all.update(list => list.map(x => x.orderId === o.orderId ? { ...x, orderStatus: updated.orderStatus } : x));
        this.busy.set(null);
        this.toast.show('success', 'Order cancelled.');
      },
      error: err => { this.busy.set(null); this.toast.show('error', errorMessage(err, 'Could not cancel the order.')); },
    });
  }
}
