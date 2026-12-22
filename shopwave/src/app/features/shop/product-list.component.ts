import { CurrencyPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, debounceTime, distinctUntilChanged, of, switchMap, tap } from 'rxjs';
import { errorMessage } from '../../core/api';
import { CartService } from '../../core/cart.service';
import { LOW_STOCK_THRESHOLD, PageResponse, Product } from '../../core/models';
import { ProductService } from '../../core/product.service';
import { ToastService } from '../../core/toast.service';
import { PaginationComponent } from '../../shared/pagination.component';
import { ProductImageComponent } from '../../shared/product-image.component';
import { ChatAssistantComponent } from './chat-assistant.component';

@Component({
  selector: 'app-product-list',
  imports: [CurrencyPipe, RouterLink, PaginationComponent, ProductImageComponent, ChatAssistantComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="page">
      <div class="page-head">
        <div>
          <h1>Shop</h1>
          <p class="muted">@if (data(); as d) { {{ d.totalElements }} product{{ d.totalElements === 1 ? '' : 's' }} } &nbsp;</p>
        </div>
        <div class="row tools">
          <input class="input search" type="search" placeholder="Search products" aria-label="Search products"
                 [value]="search()" (input)="onSearch($any($event.target).value)">
          <select class="input" aria-label="Sort products" [value]="sort()" (change)="onSort($any($event.target).value)">
            <option value="dateCreated,desc">Newest</option>
            <option value="price,asc">Price: low to high</option>
            <option value="price,desc">Price: high to low</option>
            <option value="name,asc">Name: A to Z</option>
          </select>
        </div>
      </div>

      @if (error()) {
        <div class="alert alert-error">{{ error() }} <button class="btn btn-sm" (click)="reload()">Retry</button></div>
      }

      @if (loading()) {
        <div class="grid-products">@for (i of skeletons; track i) { <div class="skeleton" style="height: 290px"></div> }</div>
      } @else if (data(); as d) {
        @if (d.content.length === 0) {
          <div class="panel empty">
            <h3>No products found</h3>
            <p>@if (search()) { Nothing matches “{{ search() }}”. Try a different search. } @else { Check back soon. }</p>
          </div>
        } @else {
          <div class="grid-products">
            @for (p of d.content; track p.uuid) {
              <article class="card panel">
                <a [routerLink]="['/product', p.uuid]" class="thumb-link" [attr.aria-label]="p.name"><app-product-image [name]="p.name" [imageUrl]="p.imageUrl" /></a>
                <div class="body">
                  <a [routerLink]="['/product', p.uuid]" class="name">{{ p.name }}</a>
                  <div class="price num">{{ p.price | currency: 'INR' }}</div>
                  @if (p.stockAvailable <= 0) { <span class="stock out">Out of stock</span> }
                  @else if (p.stockAvailable <= low) { <span class="stock low">Only {{ p.stockAvailable }} left</span> }
                  @else { <span class="stock">In stock</span> }
                  <button class="btn btn-primary btn-sm add" [disabled]="p.stockAvailable <= 0" (click)="add(p)">
                    {{ cart.quantityOf(p.uuid) ? 'Add another' : 'Add to cart' }}
                  </button>
                </div>
              </article>
            }
          </div>
          <app-pagination [page]="d.page" [size]="d.size" [totalElements]="d.totalElements" [totalPages]="d.totalPages"
                          (pageChange)="page.set($event)" />
        }
      }
    </section>
    <app-chat-assistant />
  `,
  styles: [`
    .tools { gap: 10px; flex-wrap: nowrap; } .search { width: 240px; } select.input { width: auto; }
    .card { overflow: hidden; display: flex; flex-direction: column; }
    .thumb-link { display: block; border-radius: 0; }
    .body { padding: 14px; display: flex; flex-direction: column; gap: 4px; flex: 1; }
    .name { color: var(--ink); font-weight: 650; }
    .price { font-size: 1.15rem; font-weight: 700; }
    .stock { font-size: .82rem; color: var(--ok); } .stock.low { color: var(--warn); } .stock.out { color: var(--danger); }
    .add { margin-top: auto; }
    @media (max-width: 640px) { .tools { width: 100%; } .search { flex: 1; min-width: 0; width: auto; } }
  `],
})
export class ProductListComponent {
  private readonly products = inject(ProductService);
  private readonly toast = inject(ToastService);
  readonly cart = inject(CartService);

  readonly low = LOW_STOCK_THRESHOLD;
  readonly skeletons = [1, 2, 3, 4, 5, 6, 7, 8];
  readonly pageSize = 12;

  readonly page = signal(0);
  readonly search = signal('');
  readonly sort = signal('dateCreated,desc');
  readonly nonce = signal(0);

  readonly data = signal<PageResponse<Product> | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');

  private readonly query = computed(() => ({ page: this.page(), q: this.search(), sort: this.sort(), n: this.nonce() }));

  constructor() {
    toObservable(this.query).pipe(
      debounceTime(250),
      distinctUntilChanged((a, b) => JSON.stringify(a) === JSON.stringify(b)),
      tap(() => { this.loading.set(true); this.error.set(''); }),
      // switchMap cancels the previous request, so slow responses can never overwrite newer ones
      switchMap(q => this.products.list({ page: q.page, size: this.pageSize, q: q.q, sort: q.sort }).pipe(
        catchError(err => { this.error.set(errorMessage(err, 'Could not load products.')); return of(null); }),
      )),
      takeUntilDestroyed(),
    ).subscribe(res => {
      if (res) this.data.set(res);
      this.loading.set(false);
    });
  }

  onSearch(value: string): void { this.search.set(value); this.page.set(0); }
  onSort(value: string): void { this.sort.set(value); this.page.set(0); }
  reload(): void { this.nonce.update(n => n + 1); }

  add(p: Product): void {
    const added = this.cart.add(p);
    this.toast.show(added ? 'success' : 'info', added ? `${p.name} added to cart.` : 'You already have all available stock in your cart.');
  }
}
