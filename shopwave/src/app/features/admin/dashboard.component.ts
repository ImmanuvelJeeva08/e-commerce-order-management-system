import { CurrencyPipe, DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { EMPTY, catchError, finalize, forkJoin, map, of, switchMap, tap, timer } from 'rxjs';
import { errorMessage } from '../../core/api';
import { AdminService } from '../../core/admin.service';
import { DashboardWidgetService } from '../../core/dashboard-widget.service';
import {
  AdminDashboard, AdminOrder, DashboardWidget, DashboardWidgetChartType,
  DashboardWidgetQueryResult, ORDER_STATUS_LABEL, OrderStatus, PageResponse,
} from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { PaginationComponent } from '../../shared/pagination.component';
import { StatusBadgeComponent } from '../../shared/status-badge.component';

const POLL_MS = 10_000;

interface WidgetCard {
  widget: DashboardWidget;
  result: DashboardWidgetQueryResult | null;
  error: string;
}

@Component({
  selector: 'app-admin-dashboard',
  imports: [CurrencyPipe, DatePipe, RouterLink, PaginationComponent, StatusBadgeComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="page">
      <div class="page-head">
        <div>
          <div class="eyebrow">STORE OVERVIEW</div>
          <h1>Dashboard</h1>
          <p class="muted small">Real-time overview of your store performance
            @if (updatedAt(); as t) { <span class="updated">· Updated {{ t | date: 'shortTime' }}</span> }
          </p>
        </div>
        <div class="row">
          <label class="live"><input type="checkbox" [checked]="live()" (change)="live.set($any($event.target).checked)">
            <span class="dot" [class.on]="live()"></span> Live updates
          </label>
          <button class="btn" (click)="refresh()">↻ Refresh</button>
          <a class="btn btn-primary" routerLink="/manage/widgets">＋ Configure Widgets</a>
        </div>
      </div>

      <div class="kpis">
        <article class="panel kpi revenue">
          <div class="kpi-top"><span class="kpi-icon">₹</span><span class="kpi-trend">PAID ORDERS</span></div>
          <span class="muted small">Paid Revenue</span>
          <strong class="num">{{ (summary()?.paidRevenue ?? 0) | currency: 'INR' }}</strong>
          <span class="kpi-foot">Revenue from successfully paid orders</span>
        </article>
        <article class="panel kpi orders">
          <div class="kpi-top"><span class="kpi-icon">▤</span><span class="kpi-trend">ALL TIME</span></div>
          <span class="muted small">Total Orders</span>
          <strong class="num">{{ summary()?.totalOrders ?? 0 }}</strong>
          <span class="kpi-foot">Orders created in your store</span>
        </article>
        <article class="panel kpi pending">
          <div class="kpi-top"><span class="kpi-icon">◷</span><span class="kpi-trend">ACTION NEEDED</span></div>
          <span class="muted small">Awaiting Payment</span>
          <strong class="num">{{ summary()?.pendingOrders ?? 0 }}</strong>
          <span class="kpi-foot">Orders waiting for customer payment</span>
        </article>
        <article class="panel kpi stock" [class.alert-kpi]="(summary()?.lowStockProducts ?? 0) > 0">
          <div class="kpi-top"><span class="kpi-icon">▦</span><span class="kpi-trend">INVENTORY</span></div>
          <span class="muted small">Low-stock Products</span>
          <strong class="num">{{ summary()?.lowStockProducts ?? 0 }}</strong>
          <span class="kpi-foot">Of {{ summary()?.totalProducts ?? 0 }} active products</span>
        </article>
      </div>

      <section class="custom-section">
        <div class="section-head">
          <div><h2>Custom KPI Widgets</h2><p class="muted small">Live metrics generated from your saved SQL configurations.</p></div>
          <a routerLink="/manage/widgets" class="manage-link">Manage widgets →</a>
        </div>

        @if (widgetError()) { <div class="alert alert-error">{{ widgetError() }}</div> }
        @if (widgetLoading()) {
          <div class="widget-grid">
            <div class="panel widget-skeleton skeleton"></div>
            <div class="panel widget-skeleton skeleton"></div>
          </div>
        } @else if (widgetCards().length === 0) {
          <div class="panel widget-empty">
            <span class="empty-symbol">▤</span>
            <div><strong>No custom widgets yet</strong><p class="muted small">Create a SQL-powered KPI or grid table and it will appear here.</p></div>
            <a class="btn btn-primary" routerLink="/manage/widgets">Create your first widget</a>
          </div>
        } @else {
          <div class="widget-grid">
            @for (card of widgetCards(); track card.widget.uuid) {
              <article class="panel widget-card" [style.grid-column]="'span ' + widgetSpan(card.widget)">
                <div class="widget-head">
                  <div><h3>{{ card.widget.title }}</h3><p class="muted small">{{ card.widget.description || chartTypeLabel(card.widget.chartType) }}</p></div>
                  <a routerLink="/manage/widgets" class="widget-edit" title="Edit widget">•••</a>
                </div>
                @if (card.error) {
                  <div class="widget-error">{{ card.error }}</div>
                } @else if (card.result; as result) {
                  @if (card.widget.chartType === 'KPI') {
                    <div class="metric-result"><strong>{{ firstValue(result) }}</strong><span>{{ result.columns[0] || 'Query result' }}</span></div>
                  } @else if (card.widget.chartType === 'BAR') {
                    <div class="bar-list">
                      @for (row of result.rows.slice(0, 8); track $index) {
                        <div class="bar-row"><span>{{ result.columns[0] ? formatCell(row[result.columns[0]]) : '—' }}</span><div class="bar-track"><i [style.width.%]="barWidth(row, result)"></i></div><b>{{ result.columns[1] ? formatCell(row[result.columns[1]]) : '' }}</b></div>
                      }
                    </div>
                  } @else {
                    <div class="table-wrap">
                      <table class="widget-table">
                        <thead><tr>@for (column of result.columns; track column) { <th>{{ column }}</th> }</tr></thead>
                        <tbody>
                          @for (row of result.rows.slice(0, 8); track $index) {
                            <tr>@for (column of result.columns; track column) { <td>{{ formatCell(row[column]) }}</td> }</tr>
                          }
                        </tbody>
                      </table>
                    </div>
                  }
                  @if (result.truncated) { <div class="muted tiny">Showing first 100 rows</div> }
                  @if (result.rowCount === 0) { <div class="muted tiny">No rows returned by this query.</div> }
                }
                <div class="widget-footer"><span class="widget-type">{{ chartTypeLabel(card.widget.chartType) }}</span><span class="muted tiny">Auto-generated from SQL</span></div>
              </article>
            }
          </div>
        }
      </section>

      <section class="panel orders-panel">
        <div class="toolbar">
          <div><h2>Recent Orders</h2><p class="muted small">Latest orders received by your store.</p></div>
          <div class="chips" role="tablist" aria-label="Filter by status">
            <button class="chip" role="tab" [class.active]="status() === null" (click)="setStatus(null)">All</button>
            @for (s of statuses; track s) {
              <button class="chip" role="tab" [class.active]="status() === s" (click)="setStatus(s)">{{ label[s] }}</button>
            }
          </div>
          <span class="spacer"></span>
          <label class="small muted">Rows
            <select class="input size" [value]="size()" (change)="setSize(+$any($event.target).value)">
              <option>10</option><option>20</option><option>50</option>
            </select>
          </label>
        </div>

        @if (error()) { <div class="alert alert-error m">{{ error() }}</div> }
        @if (loading()) {
          <div class="m"><div class="skeleton" style="height: 220px"></div></div>
        } @else if (data(); as d) {
          @if (d.content.length === 0) {
            <div class="empty"><h3>No orders {{ status() ? 'with this status' : 'yet' }}</h3><p>New orders appear here automatically.</p></div>
          } @else {
            <div class="table-wrap">
              <table class="table">
                <thead><tr><th>Order</th><th>Customer</th><th>Items</th><th class="right">Total</th><th>Status</th><th>Placed</th></tr></thead>
                <tbody>
                  @for (o of d.content; track o.orderId) {
                    <tr class="expandable" [class.fresh]="fresh().has(o.orderId)" (click)="toggle(o.orderId)" tabindex="0"
                        (keydown.enter)="toggle(o.orderId)" [attr.aria-expanded]="expanded() === o.orderId">
                      <td><span class="mono">#{{ o.orderId.slice(0, 8) }}</span></td>
                      <td><div class="strong">{{ o.customerName || '—' }}</div><div class="muted small">{{ o.customerEmail }}</div></td>
                      <td class="num">{{ itemCount(o) }}</td>
                      <td class="right num strong">{{ o.totalAmount | currency: 'INR' }}</td>
                      <td><app-status-badge [status]="o.orderStatus" /></td>
                      <td class="muted small">{{ o.dateCreated | date: 'dd MMM, h:mm a' }}</td>
                    </tr>
                    @if (expanded() === o.orderId) {
                      <tr class="detail"><td colspan="6">
                        @for (i of o.items; track i.productId) {
                          <div class="row line"><span class="grow">{{ i.productName }} <span class="muted">× {{ i.quantity }}</span></span>
                            <span class="num">{{ i.totalPrice | currency: 'INR' }}</span></div>
                        }
                        <div class="muted small mono idline">{{ o.orderId }}</div>
                      </td></tr>
                    }
                  }
                </tbody>
              </table>
            </div>
            <div class="m"><app-pagination [page]="d.page" [size]="d.size" [totalElements]="d.totalElements" [totalPages]="d.totalPages" (pageChange)="setPage($event)" /></div>
          }
        }
      </section>
    </section>
  `,
  styles: [`
    .page { padding-top: 8px; }
    .eyebrow { color: #3978c9; font-size: .68rem; font-weight: 800; letter-spacing: .13em; margin-bottom: 6px; }
    .page-head { align-items: center; }
    .page-head p { margin-top: 5px; }\n    .page-head .btn-primary { background: #2f73d2; border-color: #2f73d2; }
    .updated { color: #8290a2; }
    .live { display: inline-flex; align-items: center; gap: 8px; font-weight: 600; font-size: .82rem; cursor: pointer; color: #526176; }
    .live input { position: absolute; opacity: 0; width: 1px; height: 1px; }
    .dot { width: 8px; height: 8px; border-radius: 50%; background: #aab4ba; } .dot.on { background: #1fa45a; box-shadow: 0 0 0 4px rgba(31,164,90,.15); }
    .kpis { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 15px; margin-bottom: 25px; }
    .kpi { padding: 16px 18px; display: flex; flex-direction: column; gap: 4px; border-top: 3px solid #4a86d7; }
    .kpi.revenue { border-top-color: #239c78; } .kpi.orders { border-top-color: #3978d2; } .kpi.pending { border-top-color: #d49a35; } .kpi.stock { border-top-color: #8262c5; }
    .kpi strong { font-size: 1.65rem; color: #1a2c45; letter-spacing: -.03em; }
    .kpi-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 9px; }
    .kpi-icon { display: grid; place-items: center; width: 32px; height: 32px; border-radius: 9px; background: #eaf2ff; color: #3478d5; font-weight: 800; font-size: 1.05rem; }
    .revenue .kpi-icon { background: #e8f7f1; color: #239c78; } .pending .kpi-icon { background: #fff6e7; color: #c48927; } .stock .kpi-icon { background: #f2edfb; color: #8262c5; }
    .kpi-trend { color: #8190a4; font-size: .61rem; font-weight: 800; letter-spacing: .09em; }
    .kpi-foot { color: #8b97a8; font-size: .7rem; margin-top: 4px; }
    .alert-kpi strong { color: var(--danger); }
    .custom-section { margin-bottom: 24px; }
    .section-head { display: flex; justify-content: space-between; align-items: flex-end; gap: 12px; margin-bottom: 13px; }
    .section-head p { margin-top: 4px; }
    .manage-link { color: #2f73d2; font-size: .8rem; font-weight: 700; }
    .widget-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 15px; }
    .widget-card { min-width: 0; padding: 16px 18px 12px; }
    .widget-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; margin-bottom: 14px; }
    .widget-head h3 { font-size: .92rem; color: #1b2c43; }
    .widget-head p { margin-top: 3px; }
    .widget-edit { color: #8794a5; font-weight: 900; letter-spacing: 2px; }
    .widget-table { width: 100%; border-collapse: collapse; font-size: .79rem; }
    .widget-table th { background: #f3f6fa; color: #627188; text-align: left; padding: 9px 10px; font-size: .68rem; text-transform: uppercase; letter-spacing: .04em; }
    .widget-table td { border-bottom: 1px solid #edf1f5; padding: 10px; color: #35445a; }
    .widget-table tbody tr:last-child td { border-bottom: 0; }
    .metric-result { min-height: 135px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 5px; }
    .metric-result strong { font-size: 2.3rem; color: #1c3658; letter-spacing: -.04em; }
    .metric-result span { color: #7a899c; font-size: .76rem; }
    .bar-list { display: grid; gap: 13px; padding: 8px 0 14px; }
    .bar-row { display: grid; grid-template-columns: minmax(80px, 1fr) minmax(80px, 2fr) auto; gap: 10px; align-items: center; font-size: .76rem; }
    .bar-row > span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: #526176; }
    .bar-row b { font-variant-numeric: tabular-nums; color: #34445b; }
    .bar-track { height: 8px; background: #edf1f6; border-radius: 99px; overflow: hidden; }
    .bar-track i { display: block; height: 100%; border-radius: inherit; background: linear-gradient(90deg, #3478db, #35a889); }
    .widget-footer { display: flex; justify-content: space-between; align-items: center; border-top: 1px solid #edf1f5; padding-top: 9px; margin-top: 10px; }
    .widget-type { color: #4779bb; font-size: .65rem; font-weight: 800; background: #edf4ff; border-radius: 99px; padding: 3px 8px; }
    .tiny { font-size: .68rem; }
    .widget-error { padding: 12px; border-radius: 7px; background: #fff4f2; color: #963d35; font-size: .78rem; }
    .widget-empty { display: flex; align-items: center; gap: 15px; padding: 18px 20px; }
    .widget-empty strong { color: #273a55; }
    .widget-empty p { margin-top: 3px; }
    .empty-symbol { width: 42px; height: 42px; border-radius: 12px; display: grid; place-items: center; background: #edf4ff; color: #3478db; font-size: 1.3rem; }
    .widget-empty .btn { margin-left: auto; }
    .widget-skeleton { height: 190px; }
    .orders-panel { overflow: hidden; }
    .toolbar { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; padding: 16px 18px; border-bottom: 1px solid var(--line); }
    .toolbar p { margin-top: 3px; }
    .size { width: auto; padding: 4px 8px; margin-left: 6px; }
    .m { padding: 16px 18px; }
    .grow { flex: 1; } .line { padding: 2px 0; max-width: 520px; } .idline { margin-top: 8px; }
    tr.expandable:focus-visible { outline: 2px solid var(--brand); outline-offset: -2px; }
    .empty { padding: 40px 20px; }
    @media (max-width: 1100px) { .kpis { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
    @media (max-width: 760px) { .widget-grid { grid-template-columns: 1fr; } .widget-card { grid-column: span 1 !important; } .widget-empty { align-items: flex-start; flex-wrap: wrap; } .widget-empty .btn { margin-left: 0; } }
    @media (max-width: 560px) { .kpis { grid-template-columns: 1fr; } .page-head .row { width: 100%; } .toolbar { align-items: flex-start; } }
  `],
})
export class AdminDashboardComponent {
  private readonly destroyRef = inject(DestroyRef);
  private readonly admin = inject(AdminService);
  private readonly widgetService = inject(DashboardWidgetService);
  private readonly toast = inject(ToastService);

  readonly label = ORDER_STATUS_LABEL;
  readonly statuses: OrderStatus[] = ['PENDING_PAYMENT', 'PAID', 'PAYMENT_FAILED', 'PAYMENT_EXPIRED', 'PAYMENT_CANCELLED', 'CANCELLED'];

  readonly page = signal(0);
  readonly size = signal(10);
  readonly status = signal<OrderStatus | null>(null);
  readonly live = signal(true);
  private readonly nonce = signal(0);

  readonly data = signal<PageResponse<AdminOrder> | null>(null);
  readonly summary = signal<AdminDashboard | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly updatedAt = signal<Date | null>(null);
  readonly expanded = signal<string | null>(null);
  readonly fresh = signal<ReadonlySet<string>>(new Set());

  readonly widgetCards = signal<WidgetCard[]>([]);
  readonly widgetLoading = signal(true);
  readonly widgetError = signal('');

  private seen = new Set<string>();
  private lastKey = '';

  private readonly trigger = computed(() => ({
    page: this.page(), size: this.size(), status: this.status(), live: this.live(), n: this.nonce(),
  }));

  constructor() {
    this.loadCustomWidgets();
    toObservable(this.trigger).pipe(
      tap(() => this.loading.set(this.data() === null || this.lastKey !== this.key())),
      switchMap(t => (t.live ? timer(0, POLL_MS) : of(0)).pipe(
        switchMap(() => forkJoin({
          orders: this.admin.orders(t.page, t.size, t.status),
          summary: this.admin.dashboard().pipe(catchError(() => of(null))),
        }).pipe(
          catchError(err => { this.error.set(errorMessage(err, 'Could not load orders.')); this.loading.set(false); return EMPTY; }),
        )),
      )),
      takeUntilDestroyed(),
    ).subscribe(({ orders, summary }) => {
      this.error.set('');
      this.flagNewOrders(orders.content);
      this.data.set(orders);
      if (summary) this.summary.set(summary);
      this.updatedAt.set(new Date());
      this.loading.set(false);
    });
  }

  private loadCustomWidgets(): void {
    this.widgetLoading.set(true);
    this.widgetError.set('');
    this.widgetService.list(true).pipe(
      switchMap(widgets => widgets.length
        ? forkJoin(widgets.map(widget => this.widgetService.data(widget.uuid).pipe(
            map(result => ({ widget, result, error: '' } as WidgetCard)),
            catchError(err => of({ widget, result: null, error: errorMessage(err, 'This widget query failed.') } as WidgetCard)),
          )))
        : of([] as WidgetCard[])),
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.widgetLoading.set(false)),
    ).subscribe({
      next: cards => this.widgetCards.set(cards),
      error: err => this.widgetError.set(errorMessage(err, 'Could not load dashboard widgets.')),
    });
  }

  private key(): string { return `${this.page()}|${this.size()}|${this.status()}`; }

  private flagNewOrders(rows: AdminOrder[]): void {
    const key = this.key();
    if (key === this.lastKey && this.seen.size > 0) {
      const added = rows.filter(r => !this.seen.has(r.orderId)).map(r => r.orderId);
      if (added.length) {
        this.fresh.set(new Set(added));
        this.toast.show('info', `${added.length} new order${added.length > 1 ? 's' : ''} received.`);
        setTimeout(() => this.fresh.set(new Set()), 6000);
      }
    }
    this.lastKey = key;
    this.seen = new Set(rows.map(r => r.orderId));
  }

  itemCount(o: AdminOrder): number { return o.items.reduce((n, i) => n + i.quantity, 0); }
  toggle(id: string): void { this.expanded.update(cur => cur === id ? null : id); }
  refresh(): void { this.nonce.update(n => n + 1); this.loadCustomWidgets(); }
  setPage(p: number): void { this.expanded.set(null); this.page.set(p); }
  setSize(s: number): void { this.size.set(s); this.page.set(0); }
  setStatus(s: OrderStatus | null): void { this.status.set(s); this.page.set(0); this.expanded.set(null); }

  widgetSpan(widget: DashboardWidget): number { return Math.min(2, Math.max(1, widget.gridColumns || 1)); }
  chartTypeLabel(type: DashboardWidgetChartType): string {
    return type === 'KPI' ? 'KPI Number' : type === 'BAR' ? 'Bar Chart' : 'Grid Table';
  }
  firstValue(result: DashboardWidgetQueryResult): string {
    if (!result.rows.length || !result.columns.length) return '—';
    return this.formatCell(result.rows[0][result.columns[0]]);
  }
  formatCell(value: unknown): string {
    if (value === null || value === undefined) return '—';
    if (typeof value === 'number') return new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 }).format(value);
    if (typeof value === 'object') return JSON.stringify(value);
    return String(value);
  }
  barWidth(row: Record<string, unknown>, result: DashboardWidgetQueryResult): number {
    const key = result.columns[1];
    const value = Number(key ? row[key] : 0);
    const max = Math.max(1, ...result.rows.map(r => Number(key ? r[key] : 0) || 0));
    return Math.max(2, Math.min(100, value / max * 100));
  }
}
