import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';

/** Reusable pager. `page` is 0-based; emits the new 0-based page. */
@Component({
  selector: 'app-pagination',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (totalPages() > 1 || totalElements() > 0) {
      <nav class="pager" aria-label="Pagination">
        <span class="muted small num">
          @if (totalElements() > 0) { Showing {{ from() }}–{{ to() }} of {{ totalElements() }} } @else { No results }
        </span>
        @if (totalPages() > 1) {
          <div class="pages">
            <button class="btn btn-sm" [disabled]="page() === 0" (click)="go(page() - 1)" aria-label="Previous page">Previous</button>
            @for (p of pages(); track $index) {
              @if (p === -1) { <span class="gap">…</span> }
              @else {
                <button class="btn btn-sm" [class.btn-primary]="p === page()" [attr.aria-current]="p === page() ? 'page' : null"
                        (click)="go(p)">{{ p + 1 }}</button>
              }
            }
            <button class="btn btn-sm" [disabled]="page() >= totalPages() - 1" (click)="go(page() + 1)" aria-label="Next page">Next</button>
          </div>
        }
      </nav>
    }
  `,
  styles: [`
    .pager { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; padding: 14px 4px 0; }
    .pages { display: flex; gap: 6px; align-items: center; flex-wrap: wrap; }
    .gap { padding: 0 4px; color: var(--muted); }
  `],
})
export class PaginationComponent {
  readonly page = input.required<number>();
  readonly size = input.required<number>();
  readonly totalElements = input.required<number>();
  readonly totalPages = input.required<number>();
  readonly pageChange = output<number>();

  readonly from = computed(() => this.page() * this.size() + 1);
  readonly to = computed(() => Math.min((this.page() + 1) * this.size(), this.totalElements()));

  /** Compact page list, e.g. 1 … 4 5 [6] 7 8 … 20 (-1 marks an ellipsis). */
  readonly pages = computed<number[]>(() => {
    const total = this.totalPages();
    const cur = this.page();
    if (total <= 7) return Array.from({ length: total }, (_, i) => i);
    const set = new Set([0, total - 1, cur - 1, cur, cur + 1].filter(p => p >= 0 && p < total));
    const sorted = [...set].sort((a, b) => a - b);
    const out: number[] = [];
    sorted.forEach((p, i) => {
      if (i > 0 && p - sorted[i - 1] > 1) out.push(-1);
      out.push(p);
    });
    return out;
  });

  go(p: number): void {
    if (p >= 0 && p < this.totalPages() && p !== this.page()) this.pageChange.emit(p);
  }
}
