import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { API, PAYMENT_API, AI_API, errorMessage } from './api';
import { AuthService } from './auth.service';
import { ToastService } from './toast.service';

/** Adds `Authorization: Bearer <jwt>` to every call that goes to our API. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = inject(AuthService).token();
  const isApi = req.url.startsWith(`${API}/api`) || req.url.startsWith(`${API}/admin`) || req.url.startsWith(`${PAYMENT_API}/api/payments`) || req.url.startsWith(`${AI_API}/api/chat`);
  return token && isApi ? next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })) : next(req);
};

/**
 * Cross-cutting error handling:
 *  - 401 on a protected call -> clear the session and send the user to /login
 *  - network down / server errors -> toast
 * Validation and business errors (400/404/409) are left for the calling screen to show inline.
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const toast = inject(ToastService);

  return next(req).pipe(
    catchError((err: unknown) => {
      if (err instanceof HttpErrorResponse && !req.url.endsWith('/auth/login')) {
        if (err.status === 401 && auth.isLoggedIn()) {
          auth.logout(false);
          toast.show('info', 'Your session has expired. Please sign in again.');
          router.navigate(['/login'], { queryParams: { returnUrl: router.url } });
        } else if (err.status === 0 || err.status >= 500) {
          toast.show('error', errorMessage(err));
        } else if (err.status === 403) {
          toast.show('error', errorMessage(err));
        }
      }
      return throwError(() => err);
    }),
  );
};
