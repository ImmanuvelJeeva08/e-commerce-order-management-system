import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { errorMessage } from '../../core/api';
import { ConfirmService } from '../../core/confirm.service';
import { DashboardWidgetService } from '../../core/dashboard-widget.service';
import {
  DashboardWidget, DashboardWidgetChartType, DashboardWidgetQueryResult, DashboardWidgetRequest,
} from '../../core/models';
import { ToastService } from '../../core/toast.service';

@Component({
  selector: 'app-widget-configuration',
  imports: [ReactiveFormsModule, DatePipe, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="page">
      <div class="page-head">
        <div>
          <div class="eyebrow">DASHBOARD MANAGEMENT</div>
          <h1>Dashboard Configuration</h1>
          <p class="muted small">Create and manage custom KPI grid widgets using read-only SQL queries.</p>
        </div>
        <a class="btn" routerLink="/manage/dashboard">← Back to Dashboard</a>
      </div>

      @if (pageError()) { <div class="alert alert-error">{{ pageError() }}</div> }

      <div class="builder-grid">
        <section class="panel form-panel">
          <div class="panel-heading">
            <div><span class="heading-icon">＋</span><div><h2>{{ editingId() ? 'Edit Grid Widget' : 'Add New Grid Widget' }}</h2><p class="muted small">Define the metric and the query that powers it.</p></div></div>
            @if (editingId()) { <span class="editing-tag">EDITING</span> }
          </div>

          <form [formGroup]="form" (ngSubmit)="save()" novalidate>
            <div class="field" [class.invalid]="form.controls.title.invalid && form.controls.title.touched">
              <label for="widget-title">Widget Title <span>*</span></label>
              <input id="widget-title" formControlName="title" maxlength="80" placeholder="e.g. Orders by Status">
              @if (form.controls.title.invalid && form.controls.title.touched) { <span class="error">Enter a title (maximum 80 characters).</span> }
            </div>

            <div class="field">
              <label for="widget-description">Description</label>
              <input id="widget-description" formControlName="description" maxlength="240" placeholder="A short explanation shown below the title">
            </div>

            <div class="field" [class.invalid]="form.controls.querySql.invalid && form.controls.querySql.touched">
              <div class="label-row"><label for="widget-sql">SQL Query <span>*</span></label><span class="hint">Read-only SELECT</span></div>
              <div class="sql-editor">
                <div class="editor-top"><span class="editor-dot"></span><span class="editor-dot"></span><span class="editor-dot"></span><span class="editor-name">SQL EDITOR</span><span class="editor-language">MySQL</span></div>
                <textarea id="widget-sql" formControlName="querySql" spellcheck="false"
                  placeholder="SELECT order_status, COUNT(*) AS order_count&#10;FROM orders&#10;GROUP BY order_status"></textarea>
              </div>
              @if (form.controls.querySql.invalid && form.controls.querySql.touched) { <span class="error">Enter a SQL query (maximum 4,000 characters).</span> }
              <span class="hint">Only SELECT queries against orders, order_item and product are permitted. Queries have a 3-second timeout and a 100-row result limit.</span>
            </div>

            <div class="examples">
              <span class="hint">Try an example:</span>
              <button type="button" class="example-link" (click)="useExample('status')">Orders by status</button>
              <button type="button" class="example-link" (click)="useExample('revenue')">Paid revenue</button>
              <button type="button" class="example-link" (click)="useExample('stock')">Low stock</button>
            </div>

            <div class="settings-grid">
              <div class="field">
                <label for="widget-type">Widget Display</label>
                <select id="widget-type" formControlName="chartType">
                  <option value="GRID_TABLE">Grid Table</option>
                  <option value="KPI">KPI Number</option>
                  <option value="BAR">Bar Chart</option>
                </select>
              </div>
              <div class="field">
                <label for="widget-columns">Grid Width</label>
                <select id="widget-columns" formControlName="gridColumns">
                  <option [ngValue]="1">1 column</option>
                  <option [ngValue]="2">2 columns</option>
                                  </select>
              </div>
              <div class="field">
                <label for="widget-order">Display Order</label>
                <input id="widget-order" type="number" min="0" max="1000" formControlName="displayOrder">
              </div>
            </div>

            <label class="active-toggle"><input type="checkbox" formControlName="active"><span><strong>Show on dashboard</strong><small>Inactive widgets remain saved but are hidden from the dashboard.</small></span></label>

            <div class="form-actions">
              <button type="button" class="btn" (click)="preview()" [disabled]="previewing() || !form.controls.querySql.value.trim()">
                @if (previewing()) { <span class="spinner"></span> } @else { <span>▶</span> } Run Query
              </button>
              <span class="spacer"></span>
              @if (editingId()) { <button type="button" class="btn" (click)="resetForm()">Cancel</button> }
              <button type="submit" class="btn btn-primary" [disabled]="saving()">
                @if (saving()) { <span class="spinner"></span> } @else { <span>▣</span> }
                {{ editingId() ? 'Update Widget' : 'Save Configuration' }}
              </button>
            </div>
          </form>
        </section>

        <section class="panel preview-panel">
          <div class="panel-heading">
            <div><span class="preview-icon">◉</span><div><h2>Live Preview</h2><p class="muted small">See how the widget will appear on your dashboard.</p></div></div>
            @if (previewResult(); as result) { <span class="result-tag">{{ result.rowCount }} rows</span> }
          </div>

          @if (previewError()) {
            <div class="preview-error"><strong>Query could not be executed</strong><p>{{ previewError() }}</p></div>
          } @else if (previewing()) {
            <div class="preview-placeholder"><span class="spinner"></span><p>Executing query…</p></div>
          } @else if (previewResult(); as result) {
            <div class="preview-widget">
              <div class="preview-widget-head"><strong>{{ form.controls.title.value || 'Untitled widget' }}</strong><span class="muted small">{{ chartTypeLabel(form.controls.chartType.value) }}</span></div>
              @if (form.controls.chartType.value === 'KPI') {
                <div class="kpi-preview">
                  <strong>{{ firstValue(result) }}</strong>
                  <span>{{ result.columns[0] || 'Query result' }}</span>
                </div>
              } @else if (form.controls.chartType.value === 'BAR') {
                <div class="bar-list">
                  @for (row of result.rows; track $index) {
                    <div class="bar-row"><span>{{ result.columns[0] ? formatCell(row[result.columns[0]]) : '—' }}</span><div class="bar-track"><i [style.width.%]="barWidth(row, result)"></i></div><b>{{ result.columns[1] ? formatCell(row[result.columns[1]]) : '' }}</b></div>
                  }
                </div>
              } @else {
                <div class="table-wrap">
                  <table class="preview-table">
                    <thead><tr>@for (column of result.columns; track column) { <th>{{ column }}</th> }</tr></thead>
                    <tbody>
                      @for (row of result.rows.slice(0, 8); track $index) {
                        <tr>@for (column of result.columns; track column) { <td>{{ formatCell(row[column]) }}</td> }</tr>
                      }
                    </tbody>
                  </table>
                </div>
              }
              @if (result.truncated) { <p class="muted small result-note">Showing the first 100 rows.</p> }
              @if (result.rowCount === 0) { <p class="muted small result-note">The query returned no rows.</p> }
              <p class="muted tiny">Executed {{ result.executedAt | date: 'mediumTime' }}</p>
            </div>
          } @else {
            <div class="preview-placeholder">
              <div class="preview-symbol">▤</div>
              <strong>Widget preview will appear here</strong>
              <p>Enter a SELECT query and choose <b>Run Query</b> to preview the result.</p>
            </div>
          }

          <div class="security-note"><span>✓</span><p><strong>Protected query execution</strong><br>Only approved reporting tables can be queried. Write operations, comments, multiple statements and system tables are blocked.</p></div>
        </section>
      </div>

      <section class="panel saved-panel">
        <div class="saved-heading">
          <div><h2>Saved Widgets</h2><p class="muted small">Manage the widgets available to your admin dashboard.</p></div>
          <span class="count-tag">{{ widgets().length }} configured</span>
        </div>
        @if (listLoading()) {
          <div class="loading-row"><span class="spinner"></span> Loading saved widgets…</div>
        } @else if (widgets().length === 0) {
          <div class="empty"><h3>No widgets configured yet</h3><p>Create your first custom widget using the form above.</p></div>
        } @else {
          <div class="table-wrap">
            <table class="saved-table">
              <thead><tr><th>Widget</th><th>Display</th><th>SQL Query</th><th>Status</th><th>Updated</th><th class="right">Actions</th></tr></thead>
              <tbody>
                @for (widget of widgets(); track widget.uuid) {
                  <tr>
                    <td><strong>{{ widget.title }}</strong><small>{{ widget.description || 'No description' }}</small></td>
                    <td><span class="type-pill">{{ chartTypeLabel(widget.chartType) }}</span></td>
                    <td><code>{{ widget.querySql }}</code></td>
                    <td><span class="status-pill" [class.inactive]="!widget.active">{{ widget.active ? 'Active' : 'Hidden' }}</span></td>
                    <td class="muted small">{{ widget.updatedAt | date: 'dd MMM yyyy' }}</td>
                    <td class="right actions"><button class="btn btn-sm" type="button" (click)="edit(widget)">Edit</button><button class="btn btn-sm btn-danger-outline" type="button" (click)="remove(widget)">Delete</button></td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>
    </section>
  `,
  styles: [`
    .page { padding-top: 8px; }
    .eyebrow { color: #3978c9; font-size: .68rem; font-weight: 800; letter-spacing: .13em; margin-bottom: 6px; }
    .page-head { align-items: center; }
    .page-head p { margin-top: 5px; }
    .builder-grid { display: grid; grid-template-columns: minmax(0, 1.05fr) minmax(360px, .95fr); gap: 18px; align-items: stretch; }
    .panel { overflow: hidden; }
    .form-panel, .preview-panel { padding: 20px; }
    .panel-heading { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; margin-bottom: 20px; }
    .panel-heading > div { display: flex; align-items: flex-start; gap: 12px; }
    .panel-heading h2 { font-size: 1.08rem; }
    .panel-heading p { margin-top: 4px; }
    .heading-icon, .preview-icon { display: grid; place-items: center; width: 34px; height: 34px; flex: 0 0 auto; border-radius: 9px; background: #e9f1ff; color: #2f73d2; font-size: 1.35rem; font-weight: 700; }
    .preview-icon { background: #eaf7f2; color: #169b70; }
    .editing-tag, .result-tag, .count-tag { border-radius: 999px; background: #edf4ff; color: #2868b9; font-size: .68rem; font-weight: 800; padding: 5px 9px; white-space: nowrap; }
    .field { margin-bottom: 13px; }
    .field label { color: #29384b; font-size: .82rem; }
    .field label span { color: #d14d4d; }
    .label-row { display: flex; justify-content: space-between; align-items: center; }
    .hint { color: #748195; font-size: .74rem; }
    .field .hint { line-height: 1.45; }
    .sql-editor { border: 1px solid #243754; border-radius: 8px; overflow: hidden; background: #111d31; }
    .editor-top { height: 34px; display: flex; align-items: center; gap: 5px; padding: 0 12px; border-bottom: 1px solid #2a3b57; }
    .editor-dot { width: 7px; height: 7px; border-radius: 50%; background: #71839e; }
    .editor-dot:first-child { background: #e17b72; } .editor-dot:nth-child(2) { background: #e8bd62; } .editor-dot:nth-child(3) { background: #63bb8b; }
    .editor-name { color: #9fb0c8; font-size: .62rem; letter-spacing: .12em; margin-left: 8px; }
    .editor-language { margin-left: auto; color: #8ea2bf; font-size: .68rem; }
    .sql-editor textarea { display: block; width: 100%; min-height: 142px; resize: vertical; border: 0; outline: 0; border-radius: 0; padding: 14px; background: #111d31; color: #b9d6f7; font: 12px/1.65 ui-monospace, SFMono-Regular, Consolas, monospace; }
    .sql-editor textarea:focus { outline: 0; }
    .examples { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; margin: -3px 0 14px; }
    .example-link { border: 0; padding: 0; color: #2f73d2; background: none; cursor: pointer; font: inherit; font-size: .74rem; font-weight: 650; }
    .example-link:hover { text-decoration: underline; }
    .settings-grid { display: grid; grid-template-columns: 1fr 1fr .8fr; gap: 12px; }
    .settings-grid .field { min-width: 0; }
    .active-toggle { display: flex; align-items: center; gap: 10px; padding: 10px 12px; border: 1px solid #e5eaf0; border-radius: 8px; margin: 1px 0 16px; cursor: pointer; }
    .active-toggle input { accent-color: #2f73d2; width: 16px; height: 16px; }
    .active-toggle strong, .active-toggle small { display: block; }
    .active-toggle strong { font-size: .8rem; }
    .active-toggle small { color: #748195; font-size: .72rem; margin-top: 2px; }
    .form-actions { display: flex; align-items: center; gap: 8px; }
    .form-actions .btn-primary { background: #2f73d2; border-color: #2f73d2; }
    .spacer { flex: 1; }
    .preview-panel { display: flex; flex-direction: column; min-height: 500px; }
    .preview-widget { border: 1px solid #e1e7ef; border-radius: 9px; overflow: hidden; background: #fff; }
    .preview-widget-head { padding: 13px 15px; display: flex; align-items: center; justify-content: space-between; gap: 12px; background: #f8fafc; border-bottom: 1px solid #e8edf3; }
    .preview-widget-head strong { font-size: .88rem; }
    .preview-table { width: 100%; border-collapse: collapse; font-size: .8rem; }
    .preview-table th { text-align: left; padding: 10px 12px; background: #f3f6fa; color: #46556b; font-size: .72rem; white-space: nowrap; }
    .preview-table td { padding: 11px 12px; border-top: 1px solid #edf0f4; color: #334155; }
    .preview-table tbody tr:nth-child(even) { background: #fbfcfe; }
    .result-note { padding: 9px 12px 0; }
    .tiny { font-size: .68rem; padding: 10px 12px; }
    .kpi-preview { min-height: 190px; display: flex; flex-direction: column; justify-content: center; align-items: center; gap: 7px; }
    .kpi-preview strong { font-size: 2.3rem; color: #172d4c; letter-spacing: -.04em; }
    .kpi-preview span { color: #728096; font-size: .78rem; }
    .bar-list { padding: 18px; display: grid; gap: 14px; }
    .bar-row { display: grid; grid-template-columns: minmax(80px, 1fr) minmax(80px, 2fr) auto; gap: 10px; align-items: center; font-size: .78rem; }
    .bar-row > span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: #46556b; }
    .bar-row b { font-variant-numeric: tabular-nums; }
    .bar-track { height: 9px; background: #edf1f6; border-radius: 99px; overflow: hidden; }
    .bar-track i { display: block; height: 100%; border-radius: inherit; background: linear-gradient(90deg, #3478db, #35a889); }
    .preview-placeholder { flex: 1; min-height: 280px; display: flex; flex-direction: column; justify-content: center; align-items: center; text-align: center; color: #64748b; gap: 9px; padding: 20px; }
    .preview-placeholder strong { color: #334155; font-size: .9rem; }
    .preview-placeholder p { max-width: 300px; font-size: .78rem; line-height: 1.5; }
    .preview-symbol { width: 52px; height: 52px; display: grid; place-items: center; border-radius: 15px; background: #edf4ff; color: #3478db; font-size: 1.6rem; margin-bottom: 4px; }
    .preview-error { background: #fff4f2; border: 1px solid #f2d0ca; border-radius: 8px; padding: 14px; color: #963d35; font-size: .82rem; }
    .preview-error p { margin-top: 5px; }
    .security-note { display: flex; gap: 10px; padding: 12px; border-radius: 8px; background: #f0f8f5; margin-top: auto; color: #386d59; }
    .security-note > span { font-weight: 900; color: #169b70; }
    .security-note p { font-size: .72rem; line-height: 1.5; }
    .saved-panel { margin-top: 20px; }
    .saved-heading { padding: 18px 20px; display: flex; align-items: center; justify-content: space-between; gap: 12px; border-bottom: 1px solid #e7ecf2; }
    .saved-heading p { margin-top: 4px; }
    .saved-table { width: 100%; border-collapse: collapse; font-size: .82rem; }
    .saved-table th { background: #f7f9fc; color: #6a788b; font-size: .7rem; text-align: left; padding: 11px 14px; white-space: nowrap; }
    .saved-table td { padding: 12px 14px; border-top: 1px solid #edf0f4; vertical-align: middle; }
    .saved-table td:first-child { min-width: 160px; }
    .saved-table td:first-child small { display: block; color: #7b8798; font-size: .7rem; margin-top: 3px; }
    .saved-table code { display: block; max-width: 310px; color: #53647b; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: .7rem; }
    .type-pill, .status-pill { display: inline-block; border-radius: 99px; padding: 4px 8px; font-size: .68rem; font-weight: 750; background: #edf4ff; color: #2868b9; white-space: nowrap; }
    .status-pill { background: #e8f7ef; color: #198052; }
    .status-pill.inactive { background: #f0f2f5; color: #697586; }
    .actions { white-space: nowrap; }
    .actions .btn + .btn { margin-left: 6px; }
    .btn-danger-outline { color: #b54747; border-color: #f0cece; }
    .btn-danger-outline:hover { background: #fff1f1; }
    .loading-row { padding: 24px; display: flex; justify-content: center; align-items: center; gap: 10px; color: #64748b; }
    .empty { padding: 32px; }
    @media (max-width: 1050px) { .builder-grid { grid-template-columns: 1fr; } .preview-panel { min-height: 390px; } }
    @media (max-width: 650px) { .settings-grid { grid-template-columns: 1fr 1fr; } .settings-grid .field:last-child { grid-column: 1 / -1; } .form-actions { flex-wrap: wrap; } .form-actions .spacer { display: none; } .saved-heading { align-items: flex-start; } }
  `],
})
export class WidgetConfigurationComponent {
  private readonly fb = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);
  private readonly widgetService = inject(DashboardWidgetService);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(ConfirmService);

  readonly widgets = signal<DashboardWidget[]>([]);
  readonly previewResult = signal<DashboardWidgetQueryResult | null>(null);
  readonly previewError = signal('');
  readonly pageError = signal('');
  readonly listLoading = signal(true);
  readonly previewing = signal(false);
  readonly saving = signal(false);
  readonly editingId = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    title: ['', [Validators.required, Validators.maxLength(80)]],
    description: ['', [Validators.maxLength(240)]],
    querySql: ['', [Validators.required, Validators.maxLength(4000)]],
    chartType: ['GRID_TABLE' as DashboardWidgetChartType, Validators.required],
    gridColumns: [2, [Validators.required, Validators.min(1), Validators.max(4)]],
    displayOrder: [0, [Validators.required, Validators.min(0), Validators.max(1000)]],
    active: [true],
  });

  constructor() {
    this.loadWidgets();
  }

  loadWidgets(): void {
    this.listLoading.set(true);
    this.widgetService.list().pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.listLoading.set(false)),
    ).subscribe({
      next: rows => this.widgets.set(rows),
      error: err => this.pageError.set(errorMessage(err, 'Could not load saved widgets.')),
    });
  }

  useExample(which: 'status' | 'revenue' | 'stock'): void {
    const examples: Record<typeof which, string> = {
      status: `SELECT order_status, COUNT(*) AS order_count\nFROM orders\nGROUP BY order_status\nORDER BY order_count DESC`,
      revenue: `SELECT SUM(total_amount) AS paid_revenue\nFROM orders\nWHERE order_status = 'PAID'`,
      stock: `SELECT name, stock_available\nFROM product\nWHERE deleted = false AND stock_available <= 5\nORDER BY stock_available ASC\nLIMIT 10`,
    };
    this.form.controls.querySql.setValue(examples[which]);
    this.form.controls.querySql.markAsDirty();
    this.previewResult.set(null);
    this.previewError.set('');
  }

  preview(): void {
    const querySql = this.form.controls.querySql.value.trim();
    if (!querySql) {
      this.form.controls.querySql.markAsTouched();
      return;
    }
    this.previewing.set(true);
    this.previewError.set('');
    this.previewResult.set(null);
    this.widgetService.preview(querySql).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.previewing.set(false)),
    ).subscribe({
      next: result => {
        this.previewResult.set(result);
        this.toast.show('success', 'SQL query executed successfully.');
      },
      error: err => this.previewError.set(errorMessage(err, 'The query could not be executed.')),
    });
  }

  save(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.saving()) return;

    const payload: DashboardWidgetRequest = this.form.getRawValue();
    const id = this.editingId();
    this.saving.set(true);
    const request$ = id ? this.widgetService.update(id, payload) : this.widgetService.create(payload);
    request$.pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.saving.set(false)),
    ).subscribe({
      next: saved => {
        this.toast.show('success', id ? 'Widget configuration updated.' : 'Widget configuration saved.');
        this.resetForm();
        this.loadWidgets();
      },
      error: err => this.pageError.set(errorMessage(err, 'Could not save the widget configuration.')),
    });
  }

  edit(widget: DashboardWidget): void {
    this.editingId.set(widget.uuid);
    this.form.setValue({
      title: widget.title,
      description: widget.description ?? '',
      querySql: widget.querySql,
      chartType: widget.chartType,
      gridColumns: widget.gridColumns,
      displayOrder: widget.displayOrder,
      active: widget.active,
    });
    this.previewResult.set(null);
    this.previewError.set('');
    this.pageError.set('');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  async remove(widget: DashboardWidget): Promise<void> {
    const accepted = await this.confirm.ask({
      title: 'Delete dashboard widget?',
      message: `“${widget.title}” will be removed from the dashboard. This cannot be undone.`,
      confirmText: 'Delete widget',
      danger: true,
    });
    if (!accepted) return;

    this.widgetService.delete(widget.uuid).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.toast.show('success', 'Widget deleted.');
        if (this.editingId() === widget.uuid) this.resetForm();
        this.loadWidgets();
      },
      error: err => this.pageError.set(errorMessage(err, 'Could not delete the widget.')),
    });
  }

  resetForm(): void {
    this.editingId.set(null);
    this.form.reset({
      title: '', description: '', querySql: '', chartType: 'GRID_TABLE',
      gridColumns: 2, displayOrder: 0, active: true,
    });
    this.previewResult.set(null);
    this.previewError.set('');
    this.pageError.set('');
  }

  chartTypeLabel(type: DashboardWidgetChartType): string {
    return type === 'KPI' ? 'KPI Number' : type === 'BAR' ? 'Bar Chart' : 'Grid Table';
  }

  firstValue(result: DashboardWidgetQueryResult): string {
    if (!result.rows.length || !result.columns.length) return '—';
    return this.formatCell(result.rows[0][result.columns[0]]);
  }

  formatCell(value: unknown): string {
    if (value === null || value === undefined) return '—';
    if (typeof value === 'number') return new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 }).format(value);
    if (typeof value === 'object') return JSON.stringify(value);
    return String(value);
  }

  barWidth(row: Record<string, unknown>, result: DashboardWidgetQueryResult): number {
    const key = result.columns[1];
    const value = Number(key ? row[key] : 0);
    const max = Math.max(1, ...result.rows.map(r => Number(key ? r[key] : 0) || 0));
    return Math.max(2, Math.min(100, value / max * 100));
  }
}
