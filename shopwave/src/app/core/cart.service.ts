import { Injectable, computed, signal } from '@angular/core';
import { Product } from './models';

export interface CartLine { productId: string; name: string; price: number; quantity: number; maxQty: number; imageUrl?: string | null; }

const CART_KEY = 'shopwave.cart';

/** Client-side cart (signals + localStorage). The server re-prices and re-checks stock at checkout. */
@Injectable({ providedIn: 'root' })
export class CartService {
  readonly lines = signal<CartLine[]>(this.load());
  readonly count = computed(() => this.lines().reduce((n, l) => n + l.quantity, 0));
  readonly subtotal = computed(() => this.lines().reduce((sum, l) => sum + l.price * l.quantity, 0));
  /** Changes whenever the contents change; used to key the checkout idempotency token. */
  readonly signature = computed(() =>
    this.lines().map(l => `${l.productId}x${l.quantity}`).sort().join('|'));

  quantityOf(productId: string): number {
    return this.lines().find(l => l.productId === productId)?.quantity ?? 0;
  }

  /** Returns how many units were actually added (stock may cap it). */
  add(product: Product, qty = 1): number {
    const max = Math.max(0, Math.floor(product.stockAvailable));
    const current = this.quantityOf(product.uuid);
    const next = Math.min(current + qty, max);
    if (next <= current) return 0;
    const line: CartLine = { productId: product.uuid, name: product.name, price: product.price, quantity: next, maxQty: max, imageUrl: product.imageUrl ?? null };
    this.commit(ls => current ? ls.map(l => l.productId === product.uuid ? line : l) : [...ls, line]);
    return next - current;
  }

  setQuantity(productId: string, qty: number): void {
    if (qty <= 0) return this.remove(productId);
    this.commit(ls => ls.map(l => l.productId === productId ? { ...l, quantity: Math.min(qty, l.maxQty) } : l));
  }

  remove(productId: string): void {
    this.commit(ls => ls.filter(l => l.productId !== productId));
  }

  clear(): void {
    this.commit(() => []);
  }

  /**
   * Update the signal AND localStorage in the same synchronous step. (An effect() would flush later, and
   * checkout navigates away to Razorpay immediately after clear(), which would leave the old cart behind.)
   */
  private commit(change: (lines: CartLine[]) => CartLine[]): void {
    const next = change(this.lines());
    this.lines.set(next);
    localStorage.setItem(CART_KEY, JSON.stringify(next));
  }

  private load(): CartLine[] {
    try {
      const parsed = JSON.parse(localStorage.getItem(CART_KEY) ?? '[]');
      return Array.isArray(parsed) ? parsed : [];
    } catch {
      return [];
    }
  }
}
