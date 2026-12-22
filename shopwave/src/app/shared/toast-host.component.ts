import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { ToastService } from '../core/toast.service';

@Component({
  selector: 'app-toast-host',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="toasts" aria-live="polite">
      @for (t of toasts.toasts(); track t.id) {
        <div class="toast" [class]="t.kind" role="status">
          <span>{{ t.text }}</span>
          <button class="x" (click)="toasts.dismiss(t.id)" aria-label="Dismiss">×</button>
        </div>
      }
    </div>
  `,
  styles: [`
    .toasts { position: fixed; right: 16px; bottom: 16px; display: flex; flex-direction: column; gap: 8px; z-index: 100; max-width: min(380px, calc(100vw - 32px)); }
    .toast { display: flex; gap: 12px; align-items: flex-start; justify-content: space-between; padding: 11px 14px; border-radius: 8px; color: #fff; box-shadow: 0 6px 20px rgba(0,0,0,.2); font-size: .92rem; animation: in .18s ease-out; }
    .success { background: #17734a; } .error { background: #a82c2c; } .info { background: #26466f; }
    .x { background: none; border: 0; color: inherit; font-size: 1.2rem; line-height: 1; cursor: pointer; opacity: .8; }
    @keyframes in { from { transform: translateY(8px); opacity: 0; } }
  `],
})
export class ToastHostComponent {
  readonly toasts = inject(ToastService);
}
