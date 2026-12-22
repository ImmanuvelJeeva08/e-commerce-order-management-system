import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Must be signed in as a customer. Otherwise go to /login and come back afterwards. */
export const customerGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.isCustomer()) return true;
  if (auth.isAdmin()) return router.createUrlTree(['/manage']);
  return router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
};

/** Admin area: ADMIN role only. */
export const adminGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.isAdmin()) return true;
  if (auth.isCustomer()) return router.createUrlTree(['/']);
  return router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
};

/** Storefront pages are public, but admins work in /admin only. */
export const shopperGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.isAdmin() ? inject(Router).createUrlTree(['/manage']) : true;
};

/** Login / register are for signed-out users only. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.isLoggedIn() ? inject(Router).createUrlTree([auth.homeFor()]) : true;
};
