import { HttpErrorResponse } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { PageResponse } from './models';

export const API = environment.apiBaseUrl;
export const PAYMENT_API = environment.paymentApiBaseUrl;
export const AI_API = environment.aiApiBaseUrl;

/** Turns whatever the backend sent into one readable sentence. */
export function errorMessage(err: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) return 'Cannot reach the server. Check that the backend is running.';
    const body = err.error;
    if (typeof body === 'string' && body.trim()) return body;
    if (body && typeof body === 'object') {
      if (typeof body.message === 'string' && body.message) return body.message;
      // Validation errors come back as { field: message }
      const fields = Object.values(body).filter((v): v is string => typeof v === 'string');
      if (fields.length) return fields.join('; ');
    }
    if (err.status === 401) return 'Your session has expired. Please sign in again.';
    if (err.status === 403) return 'You do not have permission to do that.';
  }
  return fallback;
}

/**
 * Spring serialises a Page in more than one shape depending on version and settings:
 *   { content, totalElements, totalPages, number, size, ... }   (classic PageImpl)
 *   { content, page: { number, size, totalElements, totalPages } } (VIA_DTO mode)
 * and our own PageResponse uses page as a number. Accept all of them.
 */
export function toPageResponse<T>(raw: any): PageResponse<T> {
  const content: T[] = raw?.content ?? [];
  const meta = raw?.page && typeof raw.page === 'object' ? raw.page : raw ?? {};
  const size: number = meta.size ?? raw?.size ?? (content.length || 1);
  const totalElements: number = meta.totalElements ?? raw?.totalElements ?? content.length;
  return {
    content,
    page: meta.number ?? (typeof raw?.page === 'number' ? raw.page : 0),
    size,
    totalElements,
    totalPages: meta.totalPages ?? raw?.totalPages ?? Math.max(1, Math.ceil(totalElements / size)),
  };
}

/** Turns the relative imageUrl from the API into something an <img> can load (also works when the API is on another origin). */
export function imageSrc(url: string | null | undefined): string | null {
  if (!url) return null;
  return /^https?:\/\//i.test(url) ? url : `${API}${url}`;
}
