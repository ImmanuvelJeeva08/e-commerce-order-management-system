import { ChangeDetectionStrategy, Component, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="auth panel panel-pad">
      <h1>Sign in</h1>
      <p class="muted lead">Welcome back. Sign in to check out and track your orders.</p>

      @if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }

      <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
        <div class="field" [class.invalid]="invalid('email')">
          <label for="email">Email</label>
          <input id="email" type="email" formControlName="email" autocomplete="email">
          @if (invalid('email')) { <span class="error">Enter a valid email address.</span> }
        </div>
        <div class="field" [class.invalid]="invalid('password')">
          <label for="password">Password</label>
          <input id="password" type="password" formControlName="password" autocomplete="current-password">
          @if (invalid('password')) { <span class="error">Enter your password.</span> }
        </div>
        <button class="btn btn-primary btn-block" [disabled]="loading()">
          @if (loading()) { <span class="spinner"></span> } Sign in
        </button>
      </form>
      <p class="muted small center alt">New here? <a routerLink="/register">Create an account</a></p>
    </section>
  `,
  styles: [`.auth { max-width: 420px; margin: 48px auto; } .lead { margin: 6px 0 20px; } .alt { margin-top: 18px; }`],
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** Bound from the ?returnUrl= query param (withComponentInputBinding). */
  readonly returnUrl = input<string>();

  readonly loading = signal(false);
  readonly error = signal('');
  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });

  invalid(name: 'email' | 'password'): boolean {
    const c = this.form.controls[name];
    return c.invalid && (c.touched || c.dirty);
  }

  submit(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.loading.set(true);
    this.error.set('');
    const { email, password } = this.form.getRawValue();
    this.auth.login(email.trim(), password).subscribe({
      next: session => {
        const target = session.roles.includes('ROLE_ADMIN') ? '/manage' : (this.safeReturnUrl() ?? '/');
        this.router.navigateByUrl(target);
      },
      error: (err) => {
        this.loading.set(false);
        // The backend answers bad credentials with 401/404 depending on the case; never reveal which.
        this.error.set(err?.status >= 400 && err.status < 500
          ? 'Invalid email or password.'
          : 'Could not sign you in. Please try again.');
      },
    });
  }

  /** Only allow in-app paths, never an external URL. */
  private safeReturnUrl(): string | null {
    const url = this.returnUrl();
    return url && url.startsWith('/') && !url.startsWith('//') ? url : null;
  }
}
