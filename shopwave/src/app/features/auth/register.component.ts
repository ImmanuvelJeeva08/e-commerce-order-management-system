import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api';
import { AuthService } from '../../core/auth.service';
import { ToastService } from '../../core/toast.service';

function matchPasswords(group: AbstractControl): ValidationErrors | null {
  return group.get('password')?.value === group.get('confirm')?.value ? null : { mismatch: true };
}

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="auth panel panel-pad">
      <h1>Create your account</h1>
      <p class="muted lead">It takes a minute. Your delivery address is saved with your account.</p>

      @if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }

      <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
        <div class="form-grid">
          <div class="field" [class.invalid]="bad('name')">
            <label for="name">Full name</label>
            <input id="name" formControlName="name" autocomplete="name">
            @if (bad('name')) { <span class="error">Name is required.</span> }
          </div>
          <div class="field" [class.invalid]="bad('mobileNumber')">
            <label for="mobile">Mobile number</label>
            <input id="mobile" formControlName="mobileNumber" inputmode="tel" autocomplete="tel">
            @if (bad('mobileNumber')) { <span class="error">Enter a 10-digit mobile number.</span> }
          </div>
        </div>
        <div class="field" [class.invalid]="bad('email')">
          <label for="email">Email</label>
          <input id="email" type="email" formControlName="email" autocomplete="email">
          @if (bad('email')) { <span class="error">Enter a valid email address.</span> }
        </div>
        <div class="form-grid">
          <div class="field" [class.invalid]="bad('password')">
            <label for="password">Password</label>
            <input id="password" type="password" formControlName="password" autocomplete="new-password">
            @if (bad('password')) { <span class="error">Use at least 8 characters.</span> }
          </div>
          <div class="field" [class.invalid]="form.touched && form.hasError('mismatch')">
            <label for="confirm">Confirm password</label>
            <input id="confirm" type="password" formControlName="confirm" autocomplete="new-password">
            @if (form.touched && form.hasError('mismatch')) { <span class="error">Passwords do not match.</span> }
          </div>
        </div>

        <h3 class="sect">Delivery address</h3>
        <div formGroupName="address">
          <div class="field" [class.invalid]="bad('address.addressLine1')">
            <label for="a1">Address line 1</label>
            <input id="a1" formControlName="addressLine1" autocomplete="address-line1">
            @if (bad('address.addressLine1')) { <span class="error">Address is required.</span> }
          </div>
          <div class="field">
            <label for="a2">Address line 2 <span class="muted">(optional)</span></label>
            <input id="a2" formControlName="addressLine2" autocomplete="address-line2">
          </div>
          <div class="form-grid">
            <div class="field" [class.invalid]="bad('address.city')">
              <label for="city">City</label>
              <input id="city" formControlName="city" autocomplete="address-level2">
              @if (bad('address.city')) { <span class="error">City is required.</span> }
            </div>
            <div class="field" [class.invalid]="bad('address.state')">
              <label for="state">State</label>
              <input id="state" formControlName="state" autocomplete="address-level1">
              @if (bad('address.state')) { <span class="error">State is required.</span> }
            </div>
            <div class="field" [class.invalid]="bad('address.postalCode')">
              <label for="pin">Postal code</label>
              <input id="pin" formControlName="postalCode" inputmode="numeric" autocomplete="postal-code">
              @if (bad('address.postalCode')) { <span class="error">Postal code is required.</span> }
            </div>
            <div class="field" [class.invalid]="bad('address.country')">
              <label for="country">Country</label>
              <input id="country" formControlName="country" autocomplete="country-name">
              @if (bad('address.country')) { <span class="error">Country is required.</span> }
            </div>
          </div>
        </div>

        <button class="btn btn-primary btn-block" [disabled]="loading()">
          @if (loading()) { <span class="spinner"></span> } Create account
        </button>
      </form>
      <p class="muted small center alt">Already registered? <a routerLink="/login">Sign in</a></p>
    </section>
  `,
  styles: [`.auth { max-width: 640px; margin: 32px auto; } .lead { margin: 6px 0 20px; } .sect { margin: 6px 0 12px; } .alt { margin-top: 18px; }`],
})
export class RegisterComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);

  readonly loading = signal(false);
  readonly error = signal('');

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(80)]],
    mobileNumber: ['', [Validators.required, Validators.pattern(/^[6-9]\d{9}$/)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    confirm: ['', Validators.required],
    address: this.fb.nonNullable.group({
      addressLine1: ['', Validators.required],
      addressLine2: [''],
      city: ['', Validators.required],
      state: ['', Validators.required],
      postalCode: ['', Validators.required],
      country: ['India', Validators.required],
    }),
  }, { validators: matchPasswords });

  bad(path: string): boolean {
    const c = this.form.get(path);
    return !!c && c.invalid && (c.touched || c.dirty);
  }

  submit(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.loading.set(true);
    this.error.set('');
    const v = this.form.getRawValue();
    this.auth.register({
      name: v.name.trim(), email: v.email.trim().toLowerCase(), mobileNumber: v.mobileNumber, password: v.password,
      addresses: [v.address],
    }).subscribe({
      next: () => {
        this.toast.show('success', 'Account created. Please sign in.');
        this.router.navigate(['/login']);
      },
      error: err => {
        this.loading.set(false);
        this.error.set(err?.status === 409
          ? 'An account with this email or mobile number already exists.'
          : errorMessage(err, 'Could not create your account.'));
      },
    });
  }
}
