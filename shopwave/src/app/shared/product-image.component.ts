import { ChangeDetectionStrategy, Component, computed, input, signal } from '@angular/core';
import { imageSrc } from '../core/api';

/**
 * Shows the product's uploaded image. Products without an image (or whose image fails to load) get a
 * stable coloured tile with their initials, so lists never show broken-image icons.
 */
@Component({
  selector: 'app-product-image',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (src(); as s) {
      <img [src]="s" [alt]="name()" loading="lazy" decoding="async" (error)="failed.set(s)" [style.aspect-ratio]="ratio()">
    } @else {
      <div class="tile" [style.background]="bg()" [style.--fs]="fontSize()" [style.aspect-ratio]="ratio()" role="img" [attr.aria-label]="name()">{{ initials() }}</div>
    }
  `,
  styles: [`
    :host { display: block; border-radius: inherit; overflow: hidden; background: #e9eef0; }
    img { display: block; width: 100%; height: 100%; object-fit: cover; }
    .tile { display: grid; place-items: center; color: rgba(255,255,255,.92); font-weight: 700; letter-spacing: .02em; font-size: var(--fs, 2rem); user-select: none; }
  `],
})
export class ProductImageComponent {
  readonly name = input.required<string>();
  readonly imageUrl = input<string | null | undefined>(null);
  readonly fontSize = input('2.2rem');
  readonly ratio = input('4 / 3');

  /** URL that failed to load; a new URL (replaced image) is tried again automatically. */
  protected readonly failed = signal<string | null>(null);
  protected readonly src = computed(() => {
    const s = imageSrc(this.imageUrl());
    return s && s !== this.failed() ? s : null;
  });

  readonly initials = computed(() => {
    const words = this.name().trim().split(/\s+/).filter(Boolean);
    return (words.length > 1 ? words[0][0] + words[1][0] : (words[0] ?? '?').slice(0, 2)).toUpperCase();
  });
  readonly bg = computed(() => {
    let h = 0;
    for (const c of this.name()) h = (h * 31 + c.charCodeAt(0)) % 360;
    return `linear-gradient(135deg, hsl(${h} 42% 38%), hsl(${(h + 40) % 360} 48% 28%))`;
  });
}
