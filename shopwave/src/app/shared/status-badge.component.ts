import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { ORDER_STATUS_LABEL, OrderStatus } from '../core/models';

@Component({
  selector: 'app-status-badge',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<span class="badge" [class]="tone()">{{ label() }}</span>`,
  styles: [`
    .badge { display: inline-block; padding: 2px 10px; border-radius: 999px; font-size: .78rem; font-weight: 650; white-space: nowrap; }
    .ok { background: var(--ok-tint); color: var(--ok); }
    .warn { background: var(--warn-tint); color: var(--warn); }
    .bad { background: var(--danger-tint); color: var(--danger); }
    .info { background: var(--info-tint); color: var(--info); }
    .neutral { background: #e8ecee; color: var(--muted); }
  `],
})
export class StatusBadgeComponent {
  readonly status = input.required<OrderStatus | string>();
  readonly label = computed(() => ORDER_STATUS_LABEL[this.status() as OrderStatus] ?? this.status());
  readonly tone = computed(() => {
    switch (this.status()) {
      case 'PAID': return 'ok';
      case 'PENDING_PAYMENT': return 'warn';
      case 'PAYMENT_FAILED': return 'bad';
      case 'CREATED': return 'info';
      default: return 'neutral';
    }
  });
}
