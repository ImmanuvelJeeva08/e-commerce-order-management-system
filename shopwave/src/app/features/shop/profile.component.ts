import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api';
import { AuthService } from '../../core/auth.service';
import { CustomerService } from '../../core/customer.service';
import { CustomerDetails } from '../../core/models';

@Component({
  selector: 'app-profile',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="page">
      <h1 class="title">My account</h1>
      @if (error()) { <div class="alert alert-error">{{ error() }}</div> }
      @if (loading()) {
        <div class="skeleton" style="height: 200px"></div>
      } @else if (details(); as d) {
        <div class="grid">
          <div class="panel panel-pad stack">
            <h2>Profile</h2>
            <div><div class="muted small">Name</div><div class="strong">{{ auth.session()?.name }}</div></div>
            <div><div class="muted small">Email</div><div class="strong">{{ auth.session()?.email }}</div></div>
            <div><div class="muted small">Mobile</div><div class="strong">{{ auth.session()?.mobile }}</div></div>
            <div><div class="muted small">Orders placed</div><div class="strong num">{{ d.orderDetails.length }}</div></div>
            <a routerLink="/orders" class="btn btn-sm">View order history</a>
          </div>
          <div class="panel panel-pad stack">
            <h2>Saved addresses</h2>
            @for (a of d.addressDetails; track $index) {
              <p class="addr">{{ a.addressLine1 }}@if (a.addressLine2) {, {{ a.addressLine2 }}}<br>{{ a.city }}, {{ a.state }} {{ a.postalCode }}<br>{{ a.country }}</p>
            } @empty { <p class="muted">No addresses saved.</p> }
          </div>
        </div>
      }
    </section>
  `,
  styles: [`.title { margin-bottom: 18px; } .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(300px, 1fr)); gap: 20px; } .addr { line-height: 1.6; }`],
})
export class ProfileComponent {
  readonly auth = inject(AuthService);
  readonly details = signal<CustomerDetails | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');

  constructor() {
    const id = this.auth.userId();
    if (!id) { this.loading.set(false); return; }
    inject(CustomerService).details(id).subscribe({
      next: d => { this.details.set(d); this.loading.set(false); },
      error: err => { this.error.set(errorMessage(err, 'Could not load your account.')); this.loading.set(false); },
    });
  }
}
