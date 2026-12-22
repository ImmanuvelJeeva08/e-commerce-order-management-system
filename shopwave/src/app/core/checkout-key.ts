const KEY = 'shopwave.checkout-key';

/**
 * One idempotency key per distinct cart. Clicking "Place order" twice, refreshing, or retrying after
 * a network error re-uses the same key, so the backend returns the same order instead of creating a duplicate.
 * If the cart changes, a new key is generated (the backend rejects a key re-used with a different payload).
 */
export function checkoutKeyFor(signature: string): string {
  try {
    const saved = JSON.parse(sessionStorage.getItem(KEY) ?? 'null') as { sig: string; key: string } | null;
    if (saved?.sig === signature) return saved.key;
  } catch { /* ignore corrupted value */ }
  const key = crypto.randomUUID();
  sessionStorage.setItem(KEY, JSON.stringify({ sig: signature, key }));
  return key;
}

export function resetCheckoutKey(): void {
  sessionStorage.removeItem(KEY);
}
