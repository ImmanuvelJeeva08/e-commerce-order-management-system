import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { CartService } from '../core/cart.service';

/** Storefront chrome: header with cart + account, footer. */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="top">
      <div class="container bar">
        <a routerLink="/" class="brand" aria-label="Shopwave home"><span class="mark"></span>Shopwave</a>
        <nav class="nav">
          <a routerLink="/" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }">Shop</a>
          @if (auth.isCustomer()) { <a routerLink="/orders" routerLinkActive="on">My orders</a> }
        </nav>
        <span class="spacer"></span>
        <a routerLink="/cart" class="cart" aria-label="Cart">
          Cart
          @if (cart.count() > 0) { <span class="count num">{{ cart.count() }}</span> }
        </a>
        @if (auth.isLoggedIn()) {
          <a routerLink="/profile" class="user">{{ auth.displayName() }}</a>
          <button class="btn btn-sm" (click)="auth.logout()">Sign out</button>
        } @else {
          <a routerLink="/login" class="btn btn-sm">Sign in</a>
          <a routerLink="/register" class="btn btn-sm btn-primary">Create account</a>
        }
      </div>
    </header>
    <main class="container"><router-outlet /></main>
    <footer class="foot"><div class="container muted small">Shopwave demo storefront · Angular + Spring Boot · payments by Razorpay (test mode)</div></footer>
  `,
  styles: [`
    :host { display: flex; flex-direction: column; min-height: 100vh; }
    main { flex: 1; width: min(1180px, 100% - 32px); }
    .top { background: var(--surface); border-bottom: 1px solid var(--line); position: sticky; top: 0; z-index: 20; }
    .bar { display: flex; align-items: center; gap: 18px; min-height: 60px; }
    .brand { display: flex; align-items: center; gap: 8px; font-weight: 800; font-size: 1.15rem; color: var(--ink); letter-spacing: -.02em; }
    .brand:hover { text-decoration: none; }
    .mark { width: 14px; height: 14px; border-radius: 4px 10px 4px 10px; background: var(--brand); display: inline-block; }
    .nav { display: flex; gap: 4px; }
    .nav a { padding: 6px 10px; border-radius: 6px; color: var(--muted); font-weight: 600; }
    .nav a:hover { background: #eef2f3; text-decoration: none; }
    .nav a.on { color: var(--ink); background: #eef2f3; }
    .cart { display: inline-flex; align-items: center; gap: 6px; font-weight: 600; color: var(--ink); padding: 6px 10px; }
    .count { background: var(--accent); color: #2a1d00; border-radius: 999px; min-width: 20px; padding: 0 6px; text-align: center; font-size: .78rem; font-weight: 700; }
    .user { color: var(--muted); font-weight: 600; max-width: 160px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .foot { border-top: 1px solid var(--line); padding: 18px 0; background: var(--surface); }
    @media (max-width: 640px) { .user { display: none; } .bar { gap: 6px 8px; flex-wrap: wrap; padding-block: 8px; } .brand { margin-right: auto; } .spacer { display: none; } }
  `],
})
export class ShellComponent {
  readonly auth = inject(AuthService);
  readonly cart = inject(CartService);
}
