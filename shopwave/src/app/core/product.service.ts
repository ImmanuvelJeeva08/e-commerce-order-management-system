import { HttpClient, HttpEventType, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, filter, map } from 'rxjs';
import { API, toPageResponse } from './api';
import { ApiResponse, PageResponse, Product, ProductInput } from './models';

export interface ProductQuery { page: number; size: number; q?: string; sort?: string; }
export type UploadEvent = { kind: 'progress'; percent: number } | { kind: 'done'; product: Product };

@Injectable({ providedIn: 'root' })
export class ProductService {
  private readonly http = inject(HttpClient);
  private readonly base = `${API}/api/product`;

  list(query: ProductQuery): Observable<PageResponse<Product>> {
    let params = new HttpParams().set('page', query.page).set('size', query.size);
    if (query.q?.trim()) params = params.set('q', query.q.trim());
    if (query.sort) params = params.set('sort', query.sort);
    return this.http.get<ApiResponse<unknown>>(this.base, { params }).pipe(map(r => toPageResponse<Product>(r.data)));
  }

  get(id: string): Observable<Product> {
    return this.http.get<ApiResponse<Product>>(`${this.base}/get/${id}`).pipe(map(r => r.data));
  }

  create(input: ProductInput): Observable<Product> {
    return this.http.post<ApiResponse<Product>>(`${this.base}/create`, input).pipe(map(r => r.data));
  }

  update(input: ProductInput): Observable<Product> {
    return this.http.put<ApiResponse<Product>>(`${this.base}/update`, input).pipe(map(r => r.data));
  }

  remove(id: string): Observable<void> {
    return this.http.delete<unknown>(`${this.base}/delete/${id}`).pipe(map(() => undefined));
  }

  /** multipart upload with progress. Do not set Content-Type: the browser adds the multipart boundary. */
  uploadImage(id: string, file: File): Observable<UploadEvent> {
    const body = new FormData();
    body.append('file', file);
    return this.http
      .post<ApiResponse<Product>>(`${this.base}/${id}/image`, body, { reportProgress: true, observe: 'events' })
      .pipe(
        map((ev): UploadEvent | null => {
          if (ev.type === HttpEventType.UploadProgress) {
            return { kind: 'progress', percent: ev.total ? Math.round((100 * ev.loaded) / ev.total) : 0 };
          }
          if (ev.type === HttpEventType.Response) return { kind: 'done', product: ev.body!.data };
          return null;
        }),
        filter((e): e is UploadEvent => e !== null),
      );
  }

  removeImage(id: string): Observable<Product> {
    return this.http.delete<ApiResponse<Product>>(`${this.base}/${id}/image`).pipe(map(r => r.data));
  }
}
