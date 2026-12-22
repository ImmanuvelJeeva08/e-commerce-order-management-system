import { CurrencyPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { catchError, of, switchMap, tap } from 'rxjs';
import { CartService } from '../../core/cart.service';
import { LOW_STOCK_THRESHOLD, Product } from '../../core/models';
import { ProductService } from '../../core/product.service';
import { ToastService } from '../../core/toast.service';
import { ProductImageComponent } from '../../shared/product-image.component';

@Component({
  selector: 'app-product-detail',
  imports: [CurrencyPipe, RouterLink, ProductImageComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="page">
      <a routerLink="/" class="back small">Back to shop</a>
      @if (loading()) {
        <div class="skeleton" style="height: 340px; margin-top: 14px"></div>
      } @else if (product(); as p) {
        <div class="detail panel">
          <div class="img"><app-product-image [name]="p.name" [imageUrl]="p.imageUrl" fontSize="4rem" /></div>
          <div class="info stack">
            <h1>{{ p.name }}</h1>
            <div class="price num">{{ p.price | currency: 'INR' }}</div>
            @if (p.stockAvailable <= 0) { <p class="out strong">Out of stock</p> }
            @else if (p.stockAvailable <= low) { <p class="lowtxt strong">Only {{ p.stockAvailable }} left in stock</p> }
            @else { <p class="ok strong">In stock</p> }

            @if (p.stockAvailable > 0) {
              <div class="row">
                <div class="stepper" role="group" aria-label="Quantity">
                  <button class="btn btn-sm" (click)="qty.set(qty() - 1)" [disabled]="qty() <= 1" aria-label="Decrease">−</button>
                  <span class="num qty">{{ qty() }}</span>
                  <button class="btn btn-sm" (click)="qty.set(qty() + 1)" [disabled]="qty() >= p.stockAvailable" aria-label="Increase">+</button>
                </div>
                <button class="btn btn-primary" (click)="add(p)">Add to cart</button>
                <button class="btn" (click)="buyNow(p)">Buy now</button>
              </div>
              @if (cart.quantityOf(p.uuid); as inCart) { <p class="muted small">{{ inCart }} already in your cart.</p> }
            }
          </div>
        </div>
      } @else {
        <div class="panel empty"><h3>Product not found</h3><p>It may have been removed.</p><a class="btn" routerLink="/">Browse products</a></div>
      }
    </section>
  `,
  styles: [`
    .back { display: inline-block; }
    .detail { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 28px; padding: 22px; margin-top: 14px; }
    .img { border-radius: var(--radius); overflow: hidden; }
    .price { font-size: 1.8rem; font-weight: 750; }
    .ok { color: var(--ok); } .lowtxt { color: var(--warn); } .out { color: var(--danger); }
    .stepper { display: inline-flex; align-items: center; gap: 8px; }
    .qty { min-width: 24px; text-align: center; font-weight: 650; }
    @media (max-width: 760px) { .detail { grid-template-columns: 1fr; } }
  `],
})
export class ProductDetailComponent {
  private readonly products = inject(ProductService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  readonly cart = inject(CartService);

  /** Route param :id (bound through withComponentInputBinding). */
  readonly id = input.required<string>();
  readonly low = LOW_STOCK_THRESHOLD;
  readonly product = signal<Product | null>(null);
  readonly loading = signal(true);
  readonly qty = signal(1);

  constructor() {
    toObservable(this.id).pipe(
      tap(() => { this.loading.set(true); this.qty.set(1); }),
      switchMap(id => this.products.get(id).pipe(catchError(() => of(null)))),
      takeUntilDestroyed(),
    ).subscribe(p => { this.product.set(p); this.loading.set(false); });
  }

  add(p: Product): void {
    const added = this.cart.add(p, this.qty());
    this.toast.show(added ? 'success' : 'info', added ? `Added ${added} to your cart.` : 'You already have all available stock in your cart.');
  }

  buyNow(p: Product): void {
    if (this.cart.quantityOf(p.uuid) === 0) this.cart.add(p, this.qty());
    this.router.navigate(['/checkout']);
  }
}
