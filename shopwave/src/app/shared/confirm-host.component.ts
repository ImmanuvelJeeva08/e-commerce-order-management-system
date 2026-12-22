import { ChangeDetectionStrategy, Component, ElementRef, effect, inject, viewChild } from '@angular/core';
import { ConfirmService } from '../core/confirm.service';

@Component({
  selector: 'app-confirm-host',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <dialog #dlg (cancel)="$event.preventDefault(); confirm.answer(false)">
      @if (confirm.request(); as r) {
        <h3>{{ r.title }}</h3>
        <p class="muted msg">{{ r.message }}</p>
        <div class="row actions">
          <button class="btn" (click)="confirm.answer(false)">Cancel</button>
          <button class="btn" [class.btn-danger]="r.danger" [class.btn-primary]="!r.danger" (click)="confirm.answer(true)">
            {{ r.confirmText ?? 'Confirm' }}
          </button>
        </div>
      }
    </dialog>
  `,
  styles: [`
    dialog { border: 0; border-radius: 12px; padding: 22px; width: min(420px, calc(100vw - 32px)); box-shadow: 0 20px 60px rgba(0,0,0,.3); }
    dialog::backdrop { background: rgba(15, 25, 32, .5); }
    .msg { margin: 8px 0 18px; }
    .actions { justify-content: flex-end; }
  `],
})
export class ConfirmHostComponent {
  readonly confirm = inject(ConfirmService);
  private readonly dlg = viewChild.required<ElementRef<HTMLDialogElement>>('dlg');

  constructor() {
    effect(() => {
      const el = this.dlg().nativeElement;
      if (this.confirm.request()) { if (!el.open) el.showModal(); }
      else if (el.open) el.close();
    });
  }
}
