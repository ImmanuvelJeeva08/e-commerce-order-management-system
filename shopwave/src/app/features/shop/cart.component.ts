import { CurrencyPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ProductImageComponent } from '../../shared/product-image.component';
import { AuthService } from '../../core/auth.service';
import { CartService } from '../../core/cart.service';

@Component({
  selector: 'app-cart',
  imports: [CurrencyPipe, RouterLink, ProductImageComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="page">
      <h1 class="title">Your cart</h1>
      @if (cart.lines().length === 0) {
        <div class="panel empty">
          <h3>Your cart is empty</h3>
          <p>Add a few products and they will show up here.</p>
          <a class="btn btn-primary" routerLink="/">Browse products</a>
        </div>
      } @else {
        <div class="layout">
          <div class="panel">
            @for (l of cart.lines(); track l.productId) {
              <div class="line">
                <a class="thumb" [routerLink]="['/product', l.productId]" [attr.aria-label]="l.name"><app-product-image [name]="l.name" [imageUrl]="l.imageUrl" ratio="1 / 1" fontSize="1.1rem" /></a>
                <div class="grow">
                  <a [routerLink]="['/product', l.productId]" class="strong name">{{ l.name }}</a>
                  <div class="muted small num">{{ l.price | currency: 'INR' }} each</div>
                </div>
                <div class="stepper" role="group" [attr.aria-label]="'Quantity of ' + l.name">
                  <button class="btn btn-sm" (click)="cart.setQuantity(l.productId, l.quantity - 1)" aria-label="Decrease">−</button>
                  <span class="num qty">{{ l.quantity }}</span>
                  <button class="btn btn-sm" (click)="cart.setQuantity(l.productId, l.quantity + 1)" [disabled]="l.quantity >= l.maxQty" aria-label="Increase">+</button>
                </div>
                <div class="amt num strong">{{ l.price * l.quantity | currency: 'INR' }}</div>
                <button class="btn btn-ghost btn-sm" (click)="cart.remove(l.productId)" [attr.aria-label]="'Remove ' + l.name">Remove</button>
              </div>
            }
          </div>
          <aside class="panel panel-pad summary">
            <h2>Order summary</h2>
            <div class="row between"><span class="muted">Items ({{ cart.count() }})</span><span class="num">{{ cart.subtotal() | currency: 'INR' }}</span></div>
            <hr class="divider">
            <div class="row between total"><span>Total</span><span class="num">{{ cart.subtotal() | currency: 'INR' }}</span></div>
            <a class="btn btn-primary btn-block go" routerLink="/checkout">
              {{ auth.isCustomer() ? 'Proceed to checkout' : 'Sign in to check out' }}
            </a>
            <button class="btn btn-ghost btn-block" (click)="cart.clear()">Clear cart</button>
          </aside>
        </div>
      }
    </section>
  `,
  styles: [`
    .title { margin-bottom: 18px; }
    .layout { display: grid; grid-template-columns: minmax(0, 1fr) 320px; gap: 20px; align-items: start; }
    .line { display: flex; align-items: center; gap: 16px; padding: 16px 18px; border-bottom: 1px solid var(--line); flex-wrap: wrap; }
    .line:last-child { border-bottom: 0; }
    .thumb { width: 64px; height: 64px; border-radius: 8px; overflow: hidden; flex: none; }
    .grow { flex: 1; min-width: 140px; } .name { color: var(--ink); }
    .stepper { display: inline-flex; align-items: center; gap: 8px; } .qty { min-width: 22px; text-align: center; font-weight: 650; }
    .amt { min-width: 96px; text-align: right; }
    .between { justify-content: space-between; } .total { font-size: 1.15rem; font-weight: 700; }
    .summary { position: sticky; top: 78px; display: flex; flex-direction: column; gap: 10px; } .go { margin-top: 8px; }
    @media (max-width: 860px) { .layout { grid-template-columns: 1fr; } .summary { position: static; } }
  `],
})
export class CartComponent {
  readonly cart = inject(CartService);
  readonly auth = inject(AuthService);
}
