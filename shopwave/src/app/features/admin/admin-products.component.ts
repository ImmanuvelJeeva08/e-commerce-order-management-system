import { CurrencyPipe, DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, ElementRef, computed, effect, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, debounceTime, of, switchMap, tap } from 'rxjs';
import { errorMessage } from '../../core/api';
import { ConfirmService } from '../../core/confirm.service';
import { LOW_STOCK_THRESHOLD, PageResponse, Product } from '../../core/models';
import { ProductService } from '../../core/product.service';
import { ToastService } from '../../core/toast.service';
import { PaginationComponent } from '../../shared/pagination.component';
import { ProductImageComponent } from '../../shared/product-image.component';

const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp'];
const MAX_IMAGE_BYTES = 5 * 1024 * 1024;   // same limit as the backend

@Component({
  selector: 'app-admin-products',
  imports: [CurrencyPipe, DatePipe, ReactiveFormsModule, PaginationComponent, ProductImageComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="page">
      <div class="page-head">
        <div><h1>Products</h1><p class="muted small">Create, edit and remove what customers can buy.</p></div>
        <div class="row">
          <input class="input search" type="search" placeholder="Search products" aria-label="Search products"
                 [value]="search()" (input)="onSearch($any($event.target).value)">
          <button class="btn btn-primary" (click)="openForm()">New product</button>
        </div>
      </div>

      <div class="panel">
        @if (error()) { <div class="alert alert-error m">{{ error() }}</div> }
        @if (loading()) {
          <div class="m"><div class="skeleton" style="height: 240px"></div></div>
        } @else if (data(); as d) {
          @if (d.content.length === 0) {
            <div class="empty"><h3>{{ search() ? 'No matching products' : 'No products yet' }}</h3>
              @if (!search()) { <p>Add your first product to start selling.</p><button class="btn btn-primary" (click)="openForm()">New product</button> }
            </div>
          } @else {
            <div class="table-wrap">
              <table class="table">
                <thead><tr><th>Product</th><th class="right">Price</th><th class="right">Stock</th><th>Updated</th><th class="right">Actions</th></tr></thead>
                <tbody>
                  @for (p of d.content; track p.uuid) {
                    <tr>
                      <td>
                        <div class="prod">
                          <div class="pimg"><app-product-image [name]="p.name" [imageUrl]="p.imageUrl" ratio="1 / 1" fontSize="1rem" /></div>
                          <div><div class="strong">{{ p.name }}</div><div class="muted small mono">{{ p.uuid.slice(0, 8) }}</div></div>
                        </div>
                      </td>
                      <td class="right num">{{ p.price | currency: 'INR' }}</td>
                      <td class="right num">
                        <span [class.low]="p.stockAvailable <= low && p.stockAvailable > 0" [class.out]="p.stockAvailable <= 0">{{ p.stockAvailable }}</span>
                        @if (p.stockAvailable <= 0) { <span class="tag out">Out</span> } @else if (p.stockAvailable <= low) { <span class="tag low">Low</span> }
                      </td>
                      <td class="muted small">{{ (p.dateModified ?? p.dateCreated) | date: 'dd MMM yyyy' }}</td>
                      <td class="right">
                        <button class="btn btn-sm" (click)="openForm(p)">Edit</button>
                        <button class="btn btn-sm btn-danger" (click)="remove(p)" [disabled]="deleting() === p.uuid">Delete</button>
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
            <div class="m"><app-pagination [page]="d.page" [size]="d.size" [totalElements]="d.totalElements" [totalPages]="d.totalPages" (pageChange)="page.set($event)" /></div>
          }
        }
      </div>
    </section>

    <dialog #dlg (close)="onDialogClosed()">
      <form [formGroup]="form" (ngSubmit)="save()" novalidate>
        <h2>{{ editing() ? 'Edit product' : 'New product' }}</h2>
        @if (formError()) { <div class="alert alert-error" role="alert">{{ formError() }}</div> }

        <div class="field" [class.invalid]="bad('name')">
          <label for="pname">Name</label>
          <input id="pname" formControlName="name" maxlength="120">
          @if (bad('name')) { <span class="error">Name is required.</span> }
        </div>
        <div class="form-grid">
          <div class="field" [class.invalid]="bad('price')">
            <label for="pprice">Price (INR)</label>
            <input id="pprice" type="number" step="0.01" min="0" formControlName="price">
            @if (bad('price')) { <span class="error">Enter a price greater than 0.</span> }
          </div>
          <div class="field" [class.invalid]="bad('stockAvailable')">
            <label for="pstock">Stock</label>
            <input id="pstock" type="number" step="1" min="0" formControlName="stockAvailable">
            @if (bad('stockAvailable')) { <span class="error">Enter a whole number, 0 or more.</span> }
          </div>
        </div>

        <div class="field" [class.invalid]="!!imageError()">
          <label id="img-label">Product image</label>
          <div class="imgrow">
            <div class="drop" [class.over]="dragOver()" aria-labelledby="img-label"
                 (dragover)="onDragOver($event)" (dragleave)="dragOver.set(false)" (drop)="onDrop($event)">
              @if (previewUrl(); as pv) {
                <img [src]="pv" alt="Selected image preview">
              } @else if (existingImage(); as ex) {
                <app-product-image [name]="form.controls.name.value || 'Product'" [imageUrl]="ex" />
              } @else {
                <span class="muted small">Drop an image here</span>
              }
            </div>
            <div class="imgactions">
              <input #file type="file" accept="image/jpeg,image/png,image/webp" hidden (change)="onPick($any($event.target))">
              <button type="button" class="btn btn-sm" (click)="file.click()">{{ hasImage() ? 'Change image' : 'Choose image' }}</button>
              @if (hasImage()) { <button type="button" class="btn btn-sm btn-ghost" (click)="clearImage()">Remove image</button> }
              <span class="hint">JPEG, PNG or WebP, up to 5 MB.</span>
            </div>
          </div>
          @if (imageError()) { <span class="error">{{ imageError() }}</span> }
          @if (uploadPercent() !== null) {
            <div class="bar" role="progressbar" [attr.aria-valuenow]="uploadPercent()" aria-valuemin="0" aria-valuemax="100"><div [style.width.%]="uploadPercent()"></div></div>
          }
        </div>

        <div class="row actions">
          <button type="button" class="btn" (click)="closeForm()">Cancel</button>
          <button class="btn btn-primary" [disabled]="saving()">
            @if (saving()) { <span class="spinner"></span> } {{ editing() ? 'Save changes' : 'Create product' }}
          </button>
        </div>
      </form>
    </dialog>
  `,
  styles: [`
    .search { width: 240px; } .m { padding: 16px 18px; } .empty { padding: 44px 20px; }
    .prod { display: flex; align-items: center; gap: 12px; } .pimg { width: 44px; height: 44px; border-radius: 8px; overflow: hidden; flex: none; }
    .low { color: var(--warn); font-weight: 650; } .out { color: var(--danger); font-weight: 650; }
    .tag { font-size: .72rem; margin-left: 6px; padding: 1px 7px; border-radius: 999px; }
    .tag.low { background: var(--warn-tint); } .tag.out { background: var(--danger-tint); }
    td .btn + .btn { margin-left: 6px; }
    dialog { border: 0; border-radius: 12px; padding: 24px; width: min(520px, calc(100vw - 32px)); box-shadow: 0 20px 60px rgba(0,0,0,.3); }
    dialog::backdrop { background: rgba(15, 25, 32, .5); }
    dialog h2 { margin-bottom: 16px; } .actions { justify-content: flex-end; margin-top: 6px; }
    .imgrow { display: flex; gap: 16px; align-items: center; flex-wrap: wrap; }
    .drop { width: 168px; aspect-ratio: 4 / 3; border: 2px dashed #c6cfd4; border-radius: 10px; display: grid; place-items: center; overflow: hidden; background: #f8fafa; text-align: center; padding: 0; }
    .drop.over { border-color: var(--brand); background: var(--brand-tint); }
    .drop img { width: 100%; height: 100%; object-fit: cover; display: block; }
    .drop app-product-image { width: 100%; height: 100%; }
    .imgactions { display: flex; flex-direction: column; align-items: flex-start; gap: 8px; }
    .bar { height: 6px; border-radius: 999px; background: #e3e8ea; overflow: hidden; margin-top: 8px; }
    .bar div { height: 100%; background: var(--brand); transition: width .15s; }
  `],
})
export class AdminProductsComponent {
  private readonly products = inject(ProductService);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(ConfirmService);
  private readonly fb = inject(FormBuilder);

  readonly low = LOW_STOCK_THRESHOLD;
  readonly pageSize = 10;
  readonly page = signal(0);
  readonly search = signal('');
  private readonly nonce = signal(0);

  readonly data = signal<PageResponse<Product> | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly deleting = signal<string | null>(null);

  // --- create / edit dialog ---
  private readonly dlg = viewChild.required<ElementRef<HTMLDialogElement>>('dlg');
  readonly formOpen = signal(false);
  readonly editing = signal<Product | null>(null);
  readonly saving = signal(false);
  readonly formError = signal('');
  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    price: [0, [Validators.required, Validators.min(0.01)]],
    stockAvailable: [0, [Validators.required, Validators.min(0), Validators.pattern(/^\d+$/)]],
  });

  // --- image state (only used while the dialog is open) ---
  readonly pickedFile = signal<File | null>(null);
  readonly previewUrl = signal<string | null>(null);
  readonly removeExisting = signal(false);
  readonly imageError = signal('');
  readonly dragOver = signal(false);
  readonly uploadPercent = signal<number | null>(null);
  readonly existingImage = computed(() => (this.removeExisting() ? null : this.editing()?.imageUrl ?? null));
  readonly hasImage = computed(() => !!this.previewUrl() || !!this.existingImage());

  private readonly query = computed(() => ({ page: this.page(), q: this.search(), n: this.nonce() }));

  constructor() {
    toObservable(this.query).pipe(
      debounceTime(250),
      tap(() => { this.loading.set(this.data() === null); this.error.set(''); }),
      switchMap(q => this.products.list({ page: q.page, size: this.pageSize, q: q.q, sort: 'dateModified,desc' }).pipe(
        catchError(err => { this.error.set(errorMessage(err, 'Could not load products.')); return of(null); }),
      )),
      takeUntilDestroyed(),
    ).subscribe(res => { if (res) this.data.set(res); this.loading.set(false); });

    effect(() => {
      const el = this.dlg().nativeElement;
      if (this.formOpen() && !el.open) el.showModal();
      if (!this.formOpen() && el.open) el.close();
    });
  }

  onSearch(v: string): void { this.search.set(v); this.page.set(0); }
  private reload(): void { this.nonce.update(n => n + 1); }

  bad(name: 'name' | 'price' | 'stockAvailable'): boolean {
    const c = this.form.controls[name];
    return c.invalid && (c.touched || c.dirty);
  }

  // ---------------------------------------------------------------- dialog

  openForm(p?: Product): void {
    this.editing.set(p ?? null);
    this.formError.set('');
    this.resetImageState();
    this.form.reset({ name: p?.name ?? '', price: p?.price ?? 0, stockAvailable: p?.stockAvailable ?? 0 });
    this.formOpen.set(true);
  }
  closeForm(): void { this.formOpen.set(false); }
  onDialogClosed(): void { this.formOpen.set(false); this.resetImageState(); }

  // ---------------------------------------------------------------- image picking

  onPick(input: HTMLInputElement): void {
    const file = input.files?.[0];
    input.value = '';                      // lets the same file be chosen again later
    if (file) this.acceptFile(file);
  }
  onDragOver(e: DragEvent): void { e.preventDefault(); this.dragOver.set(true); }
  onDrop(e: DragEvent): void {
    e.preventDefault();
    this.dragOver.set(false);
    const file = e.dataTransfer?.files?.[0];
    if (file) this.acceptFile(file);
  }

  /** Client-side checks give instant feedback; the server re-checks the real file type and size. */
  private acceptFile(file: File): void {
    if (!ALLOWED_TYPES.includes(file.type)) { this.imageError.set('Use a JPEG, PNG or WebP image.'); return; }
    if (file.size > MAX_IMAGE_BYTES) { this.imageError.set('The image must be 5 MB or smaller.'); return; }
    this.revokePreview();
    this.imageError.set('');
    this.pickedFile.set(file);
    this.previewUrl.set(URL.createObjectURL(file));
    this.removeExisting.set(false);
  }

  clearImage(): void {
    if (this.pickedFile()) { this.revokePreview(); this.pickedFile.set(null); }
    else if (this.editing()?.imageUrl) this.removeExisting.set(true);
    this.imageError.set('');
  }

  private resetImageState(): void {
    this.revokePreview();
    this.pickedFile.set(null);
    this.removeExisting.set(false);
    this.imageError.set('');
    this.uploadPercent.set(null);
    this.dragOver.set(false);
  }
  private revokePreview(): void {
    const url = this.previewUrl();
    if (url) URL.revokeObjectURL(url);
    this.previewUrl.set(null);
  }

  // ---------------------------------------------------------------- save

  save(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.saving.set(true);
    this.formError.set('');
    const v = this.form.getRawValue();
    const existing = this.editing();
    const input = { name: v.name.trim(), price: Number(v.price), stockAvailable: Number(v.stockAvailable) };
    const call = existing ? this.products.update({ ...input, uuid: existing.uuid }) : this.products.create(input);
    call.subscribe({
      next: saved => this.afterSave(saved, !existing),
      error: err => { this.saving.set(false); this.formError.set(errorMessage(err, 'Could not save the product.')); },
    });
  }

  /** Step 2: the product exists now, so its image can be uploaded (or removed). */
  private afterSave(saved: Product, created: boolean): void {
    // From here on the dialog edits this product. If the image step fails the admin can fix it and save again
    // without creating a duplicate.
    this.editing.set(saved);
    const file = this.pickedFile();

    if (file) {
      this.uploadPercent.set(0);
      this.products.uploadImage(saved.uuid, file).subscribe({
        next: ev => { if (ev.kind === 'progress') this.uploadPercent.set(ev.percent); },
        error: err => this.imageStepFailed(err),
        complete: () => this.finish(created),
      });
    } else if (this.removeExisting() && saved.imageUrl) {
      this.products.removeImage(saved.uuid).subscribe({
        next: () => this.finish(created),
        error: err => this.imageStepFailed(err),
      });
    } else {
      this.finish(created);
    }
  }

  private imageStepFailed(err: unknown): void {
    this.saving.set(false);
    this.uploadPercent.set(null);
    this.formError.set(`The product was saved, but its image was not: ${errorMessage(err, 'upload failed.')} Fix the image and save again.`);
    this.reload();
  }

  private finish(created: boolean): void {
    this.saving.set(false);
    this.uploadPercent.set(null);
    this.closeForm();
    this.toast.show('success', created ? 'Product created.' : 'Product updated.');
    if (created) this.page.set(0);
    this.reload();
  }

  // ---------------------------------------------------------------- delete

  async remove(p: Product): Promise<void> {
    const ok = await this.confirm.ask({
      title: `Delete “${p.name}”?`,
      message: 'Customers will no longer see this product and its image is removed. Past orders that include it are kept.',
      confirmText: 'Delete product', danger: true,
    });
    if (!ok) return;
    this.deleting.set(p.uuid);
    this.products.remove(p.uuid).subscribe({
      next: () => {
        this.deleting.set(null);
        this.toast.show('success', 'Product deleted.');
        // Deleting the last row of a page should land on the previous page, not an empty one.
        if ((this.data()?.content.length ?? 0) === 1 && this.page() > 0) this.page.update(x => x - 1);
        else this.reload();
      },
      error: err => { this.deleting.set(null); this.toast.show('error', errorMessage(err, 'Could not delete the product.')); },
    });
  }
}
